#!/usr/bin/env bash
# Sur l'émulateur : 1) la version publiée (release, R8) démarre et reste en vie ;
# 2) parcours instrumenté complet (debug, mode rapide). Captures dans natif/captures/.
set -euo pipefail
PKG=dev.kevin.kevcargo.natif
OUT=captures
mkdir -p "$OUT"
adb logcat -c || true

echo "== Version publiée (release)"
adb install -r apk/kevcargo-natif.apk
adb shell am start -W -n "$PKG/dev.kevin.kevcargo.android.MainActivity"
sleep 12
adb exec-out screencap -p > "$OUT/release-titre.png"
if ! adb shell pidof "$PKG" >/dev/null; then
  echo "::error::La version release s'est arrêtée au démarrage"
  adb logcat -d > "$OUT/logcat.txt"; exit 1
fi
if adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: Process: $PKG" > "$OUT/crash.txt"; then
  echo "::error::Plantage de la version release"; cat "$OUT/crash.txt"; adb logcat -d > "$OUT/logcat.txt"; exit 1
fi
adb shell am force-stop "$PKG" || true
adb uninstall "$PKG"

echo "== Parcours instrumenté (debug)"
adb install -r apk/kevcargo-natif-debug.apk
adb install -r apk/kevcargo-natif-tests.apk
# Sur un émulateur fraîchement démarré, le premier lancement d'un APK debug non compilé peut
# dépasser le délai d'attache de l'instrumentation (« failed to attach »). On compile d'avance
# l'appli et les tests, puis on attend que le système soit au repos.
adb shell cmd package compile -m speed -f "$PKG" || true
adb shell cmd package compile -m speed -f "$PKG.test" || true
adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 1; done'
adb shell am wait-for-broadcast-idle 2>/dev/null || sleep 5
set +e
adb shell am instrument -w -r "$PKG.test/androidx.test.runner.AndroidJUnitRunner" | tee "$OUT/instrumentation.txt"
set -e
adb pull "/sdcard/Android/data/$PKG/files/captures" "$OUT/parcours" || true
adb logcat -d > "$OUT/logcat.txt" || true
if grep -q "FAILURES!!!\|INSTRUMENTATION_FAILED\|Process crashed" "$OUT/instrumentation.txt" || ! grep -q "^OK (" "$OUT/instrumentation.txt"; then
  echo "::error::Le parcours instrumenté a échoué"; exit 1
fi
echo "Parcours Android natif réussi."
