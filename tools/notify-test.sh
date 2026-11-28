#!/usr/bin/env bash
#
# Tests the Budgetpools update notification from outside the app.
#
#   ./tools/notify-test.sh              build and install the debug app, then post
#                                       the real update notification through it
#   ./tools/notify-test.sh --system     post a plain system notification instead
#   ./tools/notify-test.sh --status     show whether notifications are allowed
#
# Pick a device with ADB_SERIAL=<serial> when several are attached.
# The debug app runs as com.budgetpools.app.debug next to the release app and is
# the only variant that contains the test receiver.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-adb}"
if ! command -v "$ADB" >/dev/null 2>&1 && [ ! -x "$ADB" ]; then
    for candidate in "$ROOT/.android-sdk/platform-tools/adb.exe" \
                     "$HOME/AppData/Local/Android/Sdk/platform-tools/adb"; do
        if [ -x "$candidate" ]; then
            ADB="$candidate"
            break
        fi
    done
fi

PKG_DEBUG="com.budgetpools.app.debug"
PKG_RELEASE="com.budgetpools.app"
ACTION="com.budgetpools.app.TEST_UPDATE_NOTIFICATION"
RECEIVER="com.budgetpools.app.UpdateTestReceiver"
TEST_TAG="${TEST_TAG:-v9.9.9}"

adb_cmd() {
    if [ -n "${ADB_SERIAL:-}" ]; then
        "$ADB" -s "$ADB_SERIAL" "$@"
    else
        "$ADB" "$@"
    fi
}

need_adb() {
    if ! command -v "$ADB" >/dev/null 2>&1 && [ ! -x "$ADB" ]; then
        echo "adb not found. Install platform-tools or set ADB=/path/to/adb." >&2
        exit 1
    fi
    if [ -z "${ADB_SERIAL:-}" ]; then
        ADB_SERIAL="$("$ADB" devices | awk '$2 == "device" { print $1; exit }')"
        if [ -z "$ADB_SERIAL" ]; then
            echo "No ready device. Connect a phone with USB debugging on" >&2
            echo "(offline or unauthorized entries do not count)." >&2
            exit 1
        fi
    fi
    echo "Device: $ADB_SERIAL"
}

status() {
    echo "Packages:"
    adb_cmd shell pm list packages | grep -E "com\.budgetpools\.app" || echo "  Budgetpools not installed"
    echo
    echo "Update channel:"
    adb_cmd shell dumpsys notification --noredact 2>/dev/null \
        | grep -E "com\.budgetpools\.app|updates" | head -20 || true
    echo
    echo "Notification permission:"
    adb_cmd shell cmd appops get "$PKG_DEBUG" POST_NOTIFICATION 2>/dev/null || true
    adb_cmd shell cmd appops get "$PKG_RELEASE" POST_NOTIFICATION 2>/dev/null || true
}

system_post() {
    echo "Posting a system test notification..."
    adb_cmd shell cmd notification post -t "Budgetpools" bp-test \
        "Update available: ${TEST_TAG} (system test)"
    echo "A visible notification proves the device shows them, not that the app channel works."
}

install_debug() {
    echo "Building the debug variant..."
    (cd "$ROOT" && JAVA_HOME="${JAVA_HOME:-C:\\Program Files\\Eclipse Adoptium\\jdk-17.0.20.101-hotspot}" \
        .tools/gradle-8.7/bin/gradle.bat --no-daemon assembleDebug >/dev/null)
    echo "Installing $PKG_DEBUG..."
    adb_cmd install -r "$ROOT/app/build/outputs/apk/debug/app-debug.apk"
    adb_cmd shell pm grant "$PKG_DEBUG" android.permission.POST_NOTIFICATIONS 2>/dev/null || true
}

fire_app_notification() {
    echo "Triggering the real update notification in $PKG_DEBUG..."
    adb_cmd shell am broadcast -a "$ACTION" -n "$PKG_DEBUG/$RECEIVER" --es tag "$TEST_TAG"
    sleep 2
    if adb_cmd shell dumpsys notification --noredact 2>/dev/null \
            | grep -q "$PKG_DEBUG"; then
        echo "OK: the notification is posted in the system."
    else
        echo "HINT: no notification found. Check --status and the channel settings."
    fi
}

need_adb
case "${1:-}" in
    --system)
        system_post
        ;;
    --status)
        status
        ;;
    --debug|"")
        install_debug
        fire_app_notification
        ;;
    *)
        echo "Unknown option: $1" >&2
        echo "Use --debug (default), --system or --status." >&2
        exit 1
        ;;
esac
