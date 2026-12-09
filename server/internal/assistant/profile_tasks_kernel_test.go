package assistant

import (
	"encoding/json"
	"net/http"
	"slices"
	"strconv"
	"testing"

	"github.com/nwverse/persona/server/internal/assistantwire"
	"github.com/nwverse/persona/server/internal/db"
)

func TestTasksKernelSettingsLifecycle(t *testing.T) {
	store := &memStore{}
	hub := newFakeHub().withMachine()
	service := newServiceOn(t, hub, store)
	service.id = "example-manager"
	check := func(s *Service, method, body string, wantKernel, wantTodosV2 bool) string {
		t.Helper()
		response, state := permissionSettingsRequest(t, s, method, "/api/v1/assistant", s.id, "full", body)
		var wire struct {
			TasksKernel json.RawMessage `json:"tasks_kernel"`
		}
		if response.Code != http.StatusOK {
			t.Fatalf("%s %s: got %d %s, want 200", method, body, response.Code, response.Body)
		}
		if err := json.Unmarshal(response.Body.Bytes(), &wire); err != nil {
			t.Fatal(err)
		}
		if string(wire.TasksKernel) != strconv.FormatBool(wantKernel) || state.TodosV2 != wantTodosV2 {
			t.Fatalf("%s %s: got tasks_kernel=%q and todos_v2=%t, want %t and %t", method, body, wire.TasksKernel, state.TodosV2, wantKernel, wantTodosV2)
		}
		if method == http.MethodPut {
			snapshot := hub.lastSnapshot()
			if snapshot.Seq == 0 || snapshot.TasksKernel != wantKernel {
				t.Fatalf("%s %s: snapshot %d has tasks_kernel=%t, want %t", method, body, snapshot.Seq, snapshot.TasksKernel, wantKernel)
			}
		}
		return state.SettingsRevision
	}

	defaultRevision := check(service, http.MethodGet, "", true, true)
	if got := check(service, http.MethodPut, `{"tasks_kernel":false}`, false, true); got != defaultRevision {
		t.Fatalf("disabling tasks_kernel changed the to-do settings revision to %q, want %q", got, defaultRevision)
	}
	if !slices.Contains(hub.events, string(assistantwire.SettingsChangedEventType)) {
		t.Fatal("disabling tasks_kernel did not broadcast a settings change")
	}

	reloaded := newServiceOn(t, hub, store)
	reloaded.id = service.id
	check(reloaded, http.MethodGet, "", false, true)
	todosOptOutRevision := check(reloaded, http.MethodPut, `{"todos_v2":false}`, false, false)

	var stored map[string]json.RawMessage
	if ok, err := store.Setting(t.Context(), settingsKey, &stored); err != nil || !ok || string(stored["tasks_kernel"]) != "false" {
		t.Fatalf("explicit false was not persisted: tasks_kernel=%s, found=%t, err=%v", stored["tasks_kernel"], ok, err)
	}
	if got := check(reloaded, http.MethodPut, `{"tasks_kernel":null}`, true, false); got != todosOptOutRevision {
		t.Fatalf("resetting tasks_kernel changed the to-do settings revision to %q, want %q", got, todosOptOutRevision)
	}
	check(newServiceOn(t, hub, store), http.MethodGet, "", true, false)
}

func TestTasksKernelManagerHelloNamesWireSupport(t *testing.T) {
	b := NewBusHub(BusOptions{})
	params := b.client.HelloParams().(map[string]any)
	if caps := params["capabilities"].([]string); !slices.Contains(caps, assistantwire.CapabilityTaskContracts) {
		t.Fatalf("manager.hello omitted %q from %v", assistantwire.CapabilityTaskContracts, caps)
	}
}

func TestTasksKernelSettingsValidation(t *testing.T) {
	s := newServiceOn(t, newFakeHub().withMachine(), &memStore{})
	manager := s.managerIdentity()
	for _, tc := range []struct {
		name, target, role, body string
		status                   int
	}{
		{"string", manager, "full", `{"tasks_kernel":"true","todos_v2":false}`, http.StatusBadRequest},
		{"number", manager, "full", `{"tasks_kernel":1}`, http.StatusBadRequest},
		{"untargeted reset", "", "full", `{"tasks_kernel":null}`, http.StatusBadRequest},
		{"other manager", "another", "full", `{"tasks_kernel":true}`, http.StatusForbidden},
		{"read-only role", manager, "read", `{"tasks_kernel":true}`, http.StatusForbidden},
	} {
		t.Run(tc.name, func(t *testing.T) {
			response, _ := permissionSettingsRequest(t, s, http.MethodPut, "/api/v1/assistant", tc.target, tc.role, tc.body)
			if response.Code != tc.status {
				t.Fatalf("PUT returned %d %s, want %d", response.Code, response.Body, tc.status)
			}
		})
	}
	if saved, ok := s.savedSettings(t.Context()); !ok || saved.TasksKernel.isSet() || saved.TodosV2 != nil {
		t.Fatal("a rejected patch changed the saved preferences")
	}
}

func TestSettingsV2ProfileLifecycle(t *testing.T) {
	check := func(t *testing.T, newStore func(*testing.T) Store) {
		for _, tc := range []struct{ name, initial, stored string }{
			{"off", `{"timezone":"Europe/Paris","settings_v2":false}`, "false"},
			{"unset", `{"timezone":"Europe/Paris"}`, ""},
			{"on", `{"timezone":"Europe/Paris","settings_v2":true}`, "true"},
		} {
			t.Run(tc.name, func(t *testing.T) {
				const path = "/api/v1/assistant"
				ctx := t.Context()
				store := newStore(t)
				if err := store.PutSetting(ctx, settingsKey, json.RawMessage(tc.initial)); err != nil {
					t.Fatal(err)
				}
				var initial json.RawMessage
				if ok, err := store.Setting(ctx, settingsKey, &initial); err != nil || !ok {
					t.Fatalf("read seed settings: found %t, error %v", ok, err)
				}

				hub := newFakeHub().withMachine()
				s := newServiceOn(t, hub, store)
				receipt := func(method, url, body string) assistantView {
					t.Helper()
					w, view := permissionSettingsRequest(t, s, method, url, s.managerIdentity(), "full", body)
					if w.Code != http.StatusOK || !view.SettingsV2 {
						t.Fatalf("%s %s %s: want 200 and settings_v2: true, got %d %s", method, url, body, w.Code, w.Body)
					}
					return view
				}
				receipt(http.MethodGet, path, "")
				receipt(http.MethodGet, path+"?archived=true", "")
				if !s.SettingsV2Enabled(ctx) || rawSetting(t, s, settingsKey) != string(initial) {
					t.Fatal("settings v2 should be enabled without changing the stored profile")
				}

				for _, write := range []struct{ method, zone string }{
					{http.MethodPut, "UTC"}, {http.MethodPatch, "Asia/Tokyo"},
				} {
					before := rawSetting(t, s, settingsKey)
					seq := hub.lastSnapshot().Seq
					for _, body := range []string{`{}`, `{"settings_v2":null}`, `{"settings_v2":true}`, `{"settings_v2":true}`} {
						receipt(write.method, path, body)
					}
					w, _ := permissionSettingsRequest(t, s, write.method, path, s.managerIdentity(), "full",
						`{"settings_v2":false,"timezone":"America/New_York","labs_seen":["terminal"]}`)
					var conflict struct {
						Code string `json:"code"`
						Text string `json:"error"`
					}
					if err := json.Unmarshal(w.Body.Bytes(), &conflict); err != nil || w.Code != http.StatusConflict || conflict.Code != "settings_v2_graduated" || conflict.Text == "" {
						t.Fatalf("%s explicit false: %d %s, decode error %v", write.method, w.Code, w.Body, err)
					}
					if got := rawSetting(t, s, settingsKey); got != before {
						t.Fatalf("%s compatibility-only or rejected write changed the profile from %s to %s", write.method, before, got)
					}
					if hub.lastSnapshot().Seq != seq {
						t.Fatalf("%s compatibility-only or rejected write published a profile change", write.method)
					}

					view := receipt(write.method, path, `{"settings_v2":true,"timezone":`+strconv.Quote(write.zone)+`}`)
					var saved map[string]json.RawMessage
					if ok, err := store.Setting(ctx, settingsKey, &saved); err != nil || !ok ||
						string(saved["settings_v2"]) != tc.stored || string(saved["timezone"]) != strconv.Quote(write.zone) || view.Timezone != write.zone {
						t.Fatalf("%s mixed write: stored %s, view timezone %q, found %t, error %v",
							write.method, rawSetting(t, s, settingsKey), view.Timezone, ok, err)
					}
				}
			})
		}
	}
	t.Run("memory", func(t *testing.T) { check(t, func(*testing.T) Store { return &memStore{} }) })
	t.Run("postgres", func(t *testing.T) {
		check(t, func(t *testing.T) Store { return openChannelDB(t, newMigratedDatabase(t, db.ManagerSet)) })
	})
}

func TestSettingsV2ProfileWriteRequiresExplicitManagerAndBoolean(t *testing.T) {
	s := newServiceOn(t, newFakeHub().withMachine(), &memStore{})
	manager := s.managerIdentity()
	for _, tc := range []struct {
		name, target, role, body string
		status                   int
	}{
		{"string before manager check", "another", "full", `{"settings_v2":"false"}`, http.StatusBadRequest},
		{"number", manager, "full", `{"settings_v2":1}`, http.StatusBadRequest},
		{"missing manager true", "", "full", `{"settings_v2":true}`, http.StatusBadRequest},
		{"missing manager false", "", "full", `{"settings_v2":false}`, http.StatusBadRequest},
		{"different manager", "another", "full", `{"settings_v2":false}`, http.StatusForbidden},
		{"read-only role", manager, "read", `{"settings_v2":false}`, http.StatusForbidden},
	} {
		for _, method := range []string{http.MethodPut, http.MethodPatch} {
			t.Run(method+"/"+tc.name, func(t *testing.T) {
				w, _ := permissionSettingsRequest(t, s, method, "/api/v1/assistant", tc.target, tc.role, tc.body)
				if w.Code != tc.status {
					t.Fatalf("%s: %d %s, want %d", method, w.Code, w.Body, tc.status)
				}
			})
		}
	}
	if raw := rawSetting(t, s, settingsKey); raw != "" {
		t.Fatalf("a rejected patch saved settings: %s", raw)
	}
}
