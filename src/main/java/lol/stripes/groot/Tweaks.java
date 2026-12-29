package lol.stripes.groot;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
final class Tweaks {
    static final List<Tweak> ALL = Arrays.asList(new Tweak("no_meta", "No Meta", "Disables Meta metrics, bug-report and ads-ID packages and stops every telemetry daemon", "System · Privacy", false, true, "sh /data/local/tmp/.sx7k/nometa.sh", "if [ -f /data/local/tmp/.sx7k/nometa.sh ]; then sh /data/local/tmp/.sx7k/nometa.sh --stop; else pkill -9 -f '[n]ometa.sh' 2>/dev/null; rm -f /dev/.nometa_running /dev/.nometa.pid /dev/.nometa_empty.rc; for m in /system_ext/priv-app/OSUpdater/OSUpdater.apk /product/priv-app/Q4BService/Q4BService.apk /system_ext/priv-app/CompanionServer/CompanionServer.apk /system_ext/bin/telemetry /system_ext/bin/crashtelemetry /system_ext/bin/wifitelemetry /system_ext/etc/init/telemetry.rc /system_ext/etc/init/crashtelemetry.rc /system_ext/etc/init/wifitelemetry.rc /system_ext/etc/init/vendor.oculus.hardware.telemetry@1.0-service.rc; do umount \"$m\" 2>/dev/null || umount -l \"$m\" 2>/dev/null; done; settings delete global ota_update_server_url 2>/dev/null; settings delete global ota_download_url 2>/dev/null; oculuspreferences --setc app_auto_updates_enabled 1 2>/dev/null; oculuspreferences --setc update_before_shutdown_enabled 1 2>/dev/null; oculuspreferences --setc auto_up_defer_time_ms 0 2>/dev/null; for pkg in com.oculus.updater com.oculus.nux.ota com.oculus.ovrmonitormetricsservice com.oculus.devicecheckinservice com.oculus.bugreportuploader com.oculus.bugreportservice com.meta.federatedcomputing.oculus com.oculus.q4b.mdm com.oculus.q4bservice com.oculus.companion.server com.oculus.panelapp.devicepairing; do pm enable --user 0 \"$pkg\" 2>/dev/null || pm enable \"$pkg\" 2>/dev/null; done; fi; true", null), new Tweak("captive_portal", "Disable Captive Portal", "Stops Quest from blocking WiFi networks without internet access, allowing auto-connection to any network", "System · Privacy", false, true, "settings put global captive_portal_detection_enabled 0; settings put global captive_portal_mode 0", "settings put global captive_portal_detection_enabled 1; settings put global captive_portal_mode 1", null), new Tweak("spoof_build", "Spoof Build Type", "Spoofs build type. Userdebug can enable features such as Dogfood or ShellDebug. Some features need a restart", "System · Care", false, true, "RP=/debug_ramdisk/resetprop; [ -x \"$RP\" ] || RP=/data/adb/kumper/resetprop; if [ ! -x \"$RP\" ]; then RP=/data/local/tmp/.sx7k/resetprop; mkdir -p /data/local/tmp/.sx7k 2>/dev/null; ln -sf /debug_ramdisk/kumper64 \"$RP\" 2>/dev/null || ln -sf /data/adb/kumper/kumper64 \"$RP\"; fi; \"$RP\" ro.build.type userdebug", "RP=/debug_ramdisk/resetprop; [ -x \"$RP\" ] || RP=/data/adb/kumper/resetprop; if [ ! -x \"$RP\" ]; then RP=/data/local/tmp/.sx7k/resetprop; mkdir -p /data/local/tmp/.sx7k 2>/dev/null; ln -sf /debug_ramdisk/kumper64 \"$RP\" 2>/dev/null || ln -sf /data/adb/kumper/kumper64 \"$RP\"; fi; \"$RP\" ro.build.type user", null), new Tweak("protect_persist", "Protect Persist", "Locks the persist partition to read-only\nBackup is stored at /sdcard", "System · Care", false, true, "dd if=/dev/block/bootdevice/by-name/persist of=/sdcard/persist-backup.img bs=4M; blockdev --setro /dev/block/bootdevice/by-name/persist", "blockdev --setrw /dev/block/bootdevice/by-name/persist", null), new Tweak("cleanup", "Services Patcher Cleanup", "Removes Tiramisu's services patcher leftovers at /data/adb/tiramisu/services/", "System · Care", true, false, null, null, "rm -rf /data/adb/tiramisu/services"), new Tweak("rainbow_led", "Rainbow LED", "Smoothly cycles the status LED through the full hue spectrum; turns on again each time root is taken", "System · LED", false, true, "sh /data/local/tmp/.sx7k/rainbow.sh", "if [ -f /data/local/tmp/.sx7k/rainbow.sh ]; then sh /data/local/tmp/.sx7k/rainbow.sh --stop; else pkill -9 -f '[r]ainbow.sh' 2>/dev/null; rm -f /dev/.rainbowled_running /dev/.rainbowled.pid; rm -rf /dev/.rainbowled_orig /dev/.rainbowled_orig_* 2>/dev/null; for c in red green blue; do echo none > /sys/class/leds/$c/trigger 2>/dev/null; echo 0 > /sys/class/leds/$c/brightness 2>/dev/null; done; fi; true", null), new Tweak("panel_scaling", "Fixed Panel Scaling", "Makes panels change size with distance", "Home · Panels", false, true, "setprop debug.oculus.forcePanelGeometry 1", "setprop debug.oculus.forcePanelGeometry 0", null), new Tweak("infinite_panels", "Infinite Floating Panels", "Enables infinite floating panels", "Home · Panels", false, true, "setprop debug.oculus.panels_limit 0", "setprop debug.oculus.panels_limit 3", null), new Tweak("navigator_fog", "Navigator Fog", "Enables the fog effect in the navigator background", "Home · Panels", false, true, "setprop debug.oculus.navigator_fog 1", "setprop debug.oculus.navigator_fog 0", null), new Tweak("teleport", "Teleport Anywhere", "Teleport anywhere in the home environment", "Home · Panels", false, true, "setprop debug.oculus.teleport 1", "setprop debug.oculus.teleport 0", null), new Tweak("ui_switching", "UI Switching", "Switches between Navigator and Dock without rebooting", "Home · Panels", false, true, "setprop debug.oculus.navigatorUI dock", "setprop debug.oculus.navigatorUI navigator", null), new Tweak("home_installer", "Home Installer", "Installs the missing home environments (for devices without them, or that logged in with Private Quest). The build is matched to your OS version", "Home · Environments", true, false, null, null, "pm list packages -d | grep -iE 'environ|quark|home' | cut -d: -f2 | xargs -r -n1 pm install-existing --user 0"), new Tweak("proximity", "Disable Proximity Sensor", "Prevents the headset from waking or sleeping automatically", "Input · Sensors", false, true, "am broadcast -a com.oculus.vrpowermanager.prox_close", "am broadcast -a com.oculus.vrpowermanager.prox_open", null), new Tweak("guardian", "Disable Guardian", "Pauses the guardian boundary system", "Input · Sensors", false, true, "setprop debug.oculus.guardian_pause 1", "setprop debug.oculus.guardian_pause 0", null), new Tweak("gamepad", "Enable Gamepad Mode", "Unlocks Xbox Gamepad option in Meta settings\nComplete the tutorial in Meta Settings before messing with whitelist in UX Patcher", "Input · Controllers", false, true, "oculuspreferences --set multimodal_hands_and_controllers_enabled 2", "oculuspreferences --set multimodal_hands_and_controllers_enabled 0", null), new Tweak("multimodal", "Simultaneous Hands & Controllers", "Enables using hand tracking and controllers at the same time", "Input · Controllers", false, true, "oculuspreferences --set multimodal_hands_and_controllers_enabled 2", "oculuspreferences --set multimodal_hands_and_controllers_enabled 0", null), new Tweak("controller_req", "No Controller Requirement", "Disables need for controllers when launching VR Games", "Input · Controllers", false, true, "oculuspreferences --set controller_requirement_enabled 0", "oculuspreferences --set controller_requirement_enabled 1", null), new Tweak("wifi_adb", "Wireless ADB", "Enables connecting to ADB over Wi-Fi. Restarts adbd, so fsh's ADB link drops for a moment. At root the port is set for the next headset restart", "Network · ADB & USB", false, true, "setprop persist.adb.tcp.port 5555\nif command -v setsid >/dev/null 2>&1; then\n  setsid sh -c 'sleep 1; stop adbd; sleep 1; start adbd' </dev/null >/dev/null 2>&1 &\nelif command -v nohup >/dev/null 2>&1; then\n  nohup sh -c 'sleep 1; stop adbd; sleep 1; start adbd' </dev/null >/dev/null 2>&1 &\nelse\n  ( sleep 1; stop adbd; sleep 1; start adbd ) </dev/null >/dev/null 2>&1 &\nfi", "setprop persist.adb.tcp.port -1\nif command -v setsid >/dev/null 2>&1; then\n  setsid sh -c 'sleep 1; stop adbd; sleep 1; start adbd' </dev/null >/dev/null 2>&1 &\nelif command -v nohup >/dev/null 2>&1; then\n  nohup sh -c 'sleep 1; stop adbd; sleep 1; start adbd' </dev/null >/dev/null 2>&1 &\nelse\n  ( sleep 1; stop adbd; sleep 1; start adbd ) </dev/null >/dev/null 2>&1 &\nfi", null), new Tweak("usb_interceptor", "USB Interceptor", "Automatically enables MTP when USB is connected", "Network · ADB & USB", false, true, "setprop persist.sys.usb.config mtp,adb", "setprop persist.sys.usb.config adb", null), new Tweak("kill_switch", "Internet Kill Switch", "Starts off. Blocks internet access while on; turns on again each time root is taken. At root it runs alone at the end", "Network · Internet", false, false, "iptables -C OUTPUT -j REJECT 2>/dev/null || iptables -I OUTPUT -j REJECT", "while iptables -C OUTPUT -j REJECT 2>/dev/null; do iptables -D OUTPUT -j REJECT 2>/dev/null || break; done; true", null));
    static final String NO_META = "/data/local/tmp/.sx7k/nometa.sh";
    static final String NO_META_SCRIPT = "#!/system/bin/sh\n# No Meta: disables Meta telemetry/updater packages, bind-mounts blockers over\n# the updater APKs and telemetry daemons, and enforces OTA-disabling settings\n# until stopped with --stop.\nRUNFILE=/dev/.nometa_running\nPIDFILE=/dev/.nometa.pid\nEMPTYRC=/dev/.nometa_empty.rc\n\nPKGS=\"\ncom.oculus.updater\ncom.oculus.nux.ota\ncom.oculus.ovrmonitormetricsservice\ncom.oculus.devicecheckinservice\ncom.oculus.bugreportuploader\ncom.oculus.bugreportservice\ncom.meta.federatedcomputing.oculus\ncom.oculus.q4b.mdm\ncom.oculus.q4bservice\ncom.oculus.companion.server\ncom.oculus.panelapp.devicepairing\n\"\n\nPROTECTED_APKS=\"\n/system_ext/priv-app/OSUpdater/OSUpdater.apk\n/product/priv-app/Q4BService/Q4BService.apk\n/system_ext/priv-app/CompanionServer/CompanionServer.apk\n\"\n\nTELEMETRY_BINS=\"\n/system_ext/bin/telemetry\n/system_ext/bin/crashtelemetry\n/system_ext/bin/wifitelemetry\n\"\n\nTELEMETRY_RCS=\"\n/system_ext/etc/init/telemetry.rc\n/system_ext/etc/init/crashtelemetry.rc\n/system_ext/etc/init/wifitelemetry.rc\n/system_ext/etc/init/vendor.oculus.hardware.telemetry@1.0-service.rc\n\"\n\nBUSYBOX=\"\"\n\npick_busybox() {\n  if [ -x /data/adb/ksu/bin/busybox ]; then\n    BUSYBOX=/data/adb/ksu/bin/busybox\n  elif command -v busybox >/dev/null 2>&1; then\n    BUSYBOX=busybox\n  else\n    BUSYBOX=\"\"\n  fi\n}\n\nmounted_path() {\n  grep -qF \" $1 \" /proc/mounts 2>/dev/null\n}\n\nbind_true() {\n  target=\"$1\"\n  [ -f \"$target\" ] || return 0\n  mounted_path \"$target\" && return 0\n  if [ -n \"$BUSYBOX\" ]; then\n    \"$BUSYBOX\" mount -o bind /system/bin/true \"$target\" 2>/dev/null && return 0\n  fi\n  mount -o bind /system/bin/true \"$target\" 2>/dev/null\n}\n\nbind_empty() {\n  target=\"$1\"\n  [ -f \"$target\" ] || return 0\n  mounted_path \"$target\" && return 0\n  if [ -n \"$BUSYBOX\" ]; then\n    \"$BUSYBOX\" mount -o bind \"$EMPTYRC\" \"$target\" 2>/dev/null && return 0\n  fi\n  mount -o bind \"$EMPTYRC\" \"$target\" 2>/dev/null\n}\n\nunmount_path() {\n  target=\"$1\"\n  [ -n \"$target\" ] || return 0\n  umount \"$target\" 2>/dev/null && return 0\n  if [ -n \"$BUSYBOX\" ]; then\n    \"$BUSYBOX\" umount \"$target\" 2>/dev/null && return 0\n  fi\n  umount -l \"$target\" 2>/dev/null || true\n}\n\nread_pidfile() {\n  [ -f \"$PIDFILE\" ] || return 1\n  p=$(tr -cd '0-9' < \"$PIDFILE\" 2>/dev/null)\n  [ -n \"$p\" ] || return 1\n  echo \"$p\"\n}\n\npid_is_loop() {\n  p=\"$1\"\n  case \"$p\" in ''|*[!0-9]*) return 1 ;; esac\n  kill -0 \"$p\" 2>/dev/null || return 1\n  tr '\\0' ' ' < \"/proc/$p/cmdline\" 2>/dev/null | grep -q 'nometa\\.sh'\n}\n\nfind_loops() {\n  seen=\"\"\n  if [ -f \"$PIDFILE\" ]; then\n    p=$(read_pidfile)\n    if [ -n \"$p\" ] && pid_is_loop \"$p\"; then\n      echo \"$p\"\n      seen=\" $p \"\n    fi\n  fi\n  if command -v pgrep >/dev/null 2>&1; then\n    for p in $(pgrep -f '[n]ometa\\.sh --loop' 2>/dev/null); do\n      case \"$seen\" in *\" $p \"*) continue ;; esac\n      pid_is_loop \"$p\" || continue\n      echo \"$p\"\n      seen=\"$seen$p \"\n    done\n  fi\n}\n\ndisable_all() {\n  pick_busybox\n  : > \"$EMPTYRC\" 2>/dev/null\n\n  for apk in $PROTECTED_APKS; do\n    bind_true \"$apk\"\n  done\n  for bin in $TELEMETRY_BINS; do\n    bind_true \"$bin\"\n  done\n  for rc in $TELEMETRY_RCS; do\n    bind_empty \"$rc\"\n  done\n\n  for pkg in $PKGS; do\n    pkill -f \"$pkg\" 2>/dev/null\n    am force-stop \"$pkg\" 2>/dev/null\n  done\n  for bin in $TELEMETRY_BINS; do\n    pkill -f \"$bin\" 2>/dev/null\n  done\n  pkill -f \"vendor.oculus.hardware.telemetry\" 2>/dev/null\n  setprop ctl.stop telemetry 2>/dev/null\n  setprop ctl.stop crashtelemetry 2>/dev/null\n  setprop ctl.stop wifitelemetry 2>/dev/null\n  setprop ctl.stop oculus-hardware-telemetry-1-0 2>/dev/null\n\n  for pkg in $PKGS; do\n    if pm path \"$pkg\" >/dev/null 2>&1; then\n      pm disable-user --user 0 \"$pkg\" >/dev/null 2>&1\n    fi\n  done\n\n  settings put global ota_update_server_url http://127.0.0.1/ 2>/dev/null\n  settings put global ota_download_url http://127.0.0.1/ 2>/dev/null\n  oculuspreferences --setc auto_up_defer_time_ms 999999999999 2>/dev/null\n  oculuspreferences --setc app_auto_updates_enabled 0 2>/dev/null\n  oculuspreferences --setc update_before_shutdown_enabled 0 2>/dev/null\n  update_engine_client --cancel 2>/dev/null\n  update_engine_client --reset_status 2>/dev/null\n}\n\nrestore_all() {\n  pick_busybox\n  for apk in $PROTECTED_APKS; do\n    unmount_path \"$apk\"\n  done\n  for bin in $TELEMETRY_BINS; do\n    unmount_path \"$bin\"\n  done\n  for rc in $TELEMETRY_RCS; do\n    unmount_path \"$rc\"\n  done\n  rm -f \"$EMPTYRC\" 2>/dev/null\n\n  settings delete global ota_update_server_url 2>/dev/null\n  settings delete global ota_download_url 2>/dev/null\n  oculuspreferences --setc auto_up_defer_time_ms 0 2>/dev/null\n  oculuspreferences --setc app_auto_updates_enabled 1 2>/dev/null\n  oculuspreferences --setc update_before_shutdown_enabled 1 2>/dev/null\n\n  for pkg in $PKGS; do\n    pm enable --user 0 \"$pkg\" >/dev/null 2>&1 || pm enable \"$pkg\" >/dev/null 2>&1\n  done\n\n  setprop ctl.start telemetry 2>/dev/null\n  setprop ctl.start crashtelemetry 2>/dev/null\n  setprop ctl.start wifitelemetry 2>/dev/null\n  setprop ctl.start oculus-hardware-telemetry-1-0 2>/dev/null\n  update_engine_client --reset_status 2>/dev/null\n}\n\nstart_loop() {\n  for p in $(find_loops); do\n    echo \"nometa already running (pid $p)\"\n    return 0\n  done\n  if [ \"$(id -u 2>/dev/null)\" != \"0\" ]; then\n    echo \"nometa needs root\" >&2\n    return 1\n  fi\n  rm -f \"$RUNFILE\" \"$PIDFILE\"\n  if command -v setsid >/dev/null 2>&1; then\n    setsid sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  elif command -v nohup >/dev/null 2>&1; then\n    nohup sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  else\n    sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  fi\n  i=0\n  while [ \"$i\" -lt 20 ]; do\n    p=$(read_pidfile)\n    if [ -n \"$p\" ] && pid_is_loop \"$p\"; then\n      echo \"nometa started (pid $p)\"\n      return 0\n    fi\n    sleep 0.1 2>/dev/null || sleep 1\n    i=$((i + 1))\n  done\n  echo \"nometa loop did not start\" >&2\n  return 1\n}\n\nstop_loop() {\n  for p in $(find_loops); do\n    kill -TERM \"$p\" 2>/dev/null\n  done\n  sleep 0.2 2>/dev/null || true\n  pids=$(find_loops)\n  for p in $pids; do\n    pkill -9 -P \"$p\" 2>/dev/null\n    kill -9 \"$p\" 2>/dev/null\n  done\n  if command -v pkill >/dev/null 2>&1; then\n    pkill -9 -f '[n]ometa\\.sh --loop' 2>/dev/null\n  fi\n  rm -f \"$RUNFILE\" \"$PIDFILE\"\n  restore_all\n  echo \"nometa stopped\"\n  return 0\n}\n\nloop_main() {\n  existing=$(read_pidfile)\n  if [ -n \"$existing\" ] && [ \"$existing\" != \"$$\" ] && pid_is_loop \"$existing\"; then\n    exit 0\n  fi\n  echo $$ > \"$PIDFILE\"\n  touch \"$RUNFILE\"\n  trap 'rm -f \"$RUNFILE\" \"$PIDFILE\"; exit 0' TERM INT HUP\n\n  i=0\n  while [ \"$i\" -lt 13 ]; do\n    disable_all\n    if ! pm path com.oculus.updater >/dev/null 2>&1 \\\n       || [ \"$(pm list packages -d 2>/dev/null | grep -c com.oculus.updater)\" -ge 1 ] \\\n       || mounted_path /system_ext/priv-app/OSUpdater/OSUpdater.apk; then\n      break\n    fi\n    i=$((i + 1))\n    sleep 10\n  done\n\n  while true; do\n    sleep 300\n    disable_all\n  done\n}\n\ncase \"$1\" in\n  --loop)\n    loop_main\n    exit 0\n    ;;\n  --stop)\n    stop_loop\n    exit $?\n    ;;\n  --status)\n    p=\"\"\n    for x in $(find_loops); do\n      p=\"$x\"\n      break\n    done\n    if [ -n \"$p\" ]; then\n      echo \"running (pid $p)\"\n      exit 0\n    fi\n    echo \"stopped\"\n    exit 1\n    ;;\n  \"\"|--start)\n    start_loop\n    exit $?\n    ;;\n  *)\n    echo \"usage: $0 [--start|--stop|--status]\" >&2\n    exit 2\n    ;;\nesac\n";
    static final String RAINBOW = "/data/local/tmp/.sx7k/rainbow.sh";
    static final String RAINBOW_SCRIPT = "#!/system/bin/sh\n# Rainbow LED: smoothly cycles the status LED RGB channels. --stop kills the\n# loop and restores the LED triggers and brightness captured when it started.\nRUNFILE=/dev/.rainbowled_running\nPIDFILE=/dev/.rainbowled.pid\nORIGDIR=/dev/.rainbowled_orig\nCHANNELS=\"red green blue\"\nSTEP=6\nTICK=0.05\n\nled_dir() {\n  for d in \"/sys/class/leds/$1\" \"/sys/class/leds/led:$1\" \"/sys/class/leds/led:$1-color\"; do\n    if [ -d \"$d\" ]; then\n      echo \"$d\"\n      return 0\n    fi\n  done\n  return 1\n}\n\nread_pidfile() {\n  [ -f \"$PIDFILE\" ] || return 1\n  p=$(tr -cd '0-9' < \"$PIDFILE\" 2>/dev/null)\n  [ -n \"$p\" ] || return 1\n  echo \"$p\"\n}\n\npid_is_loop() {\n  p=\"$1\"\n  case \"$p\" in ''|*[!0-9]*) return 1 ;; esac\n  kill -0 \"$p\" 2>/dev/null || return 1\n  tr '\\0' ' ' < \"/proc/$p/cmdline\" 2>/dev/null | grep -q 'rainbow\\.sh'\n}\n\nfind_loops() {\n  seen=\"\"\n  if [ -f \"$PIDFILE\" ]; then\n    p=$(read_pidfile)\n    if [ -n \"$p\" ] && pid_is_loop \"$p\"; then\n      echo \"$p\"\n      seen=\" $p \"\n    fi\n  fi\n  if command -v pgrep >/dev/null 2>&1; then\n    for p in $(pgrep -f '[r]ainbow\\.sh --loop' 2>/dev/null); do\n      case \"$seen\" in *\" $p \"*) continue ;; esac\n      pid_is_loop \"$p\" || continue\n      echo \"$p\"\n      seen=\"$seen$p \"\n    done\n  fi\n}\n\nhue_to_rgb() {\n  h=$1\n  i=$(( (h / 60) % 6 ))\n  f=$(( h * 1000 / 60 - i * 1000 ))\n  q=$(( 1000 - f ))\n  case $i in\n    0) R=1000; G=$f;   B=0 ;;\n    1) R=$q;   G=1000; B=0 ;;\n    2) R=0;    G=1000; B=$f ;;\n    3) R=0;    G=$q;   B=1000 ;;\n    4) R=$f;   G=0;    B=1000 ;;\n    5) R=1000; G=0;    B=$q ;;\n  esac\n}\n\nsave_orig() {\n  mkdir -p \"$ORIGDIR\" 2>/dev/null || return 1\n  for ch in $CHANNELS; do\n    d=$(led_dir \"$ch\") || continue\n    if [ ! -f \"$ORIGDIR/$ch.trigger\" ]; then\n      raw=$(cat \"$d/trigger\" 2>/dev/null)\n      active=$(printf '%s\\n' \"$raw\" | tr ' ' '\\n' | sed -n 's/^\\[\\(.*\\)\\]$/\\1/p' | head -n 1)\n      if [ -z \"$active\" ]; then\n        active=$(printf '%s' \"$raw\" | tr ' ' '\\n' | head -n 1)\n      fi\n      [ -n \"$active\" ] || active=none\n      printf '%s\\n' \"$active\" > \"$ORIGDIR/$ch.trigger\"\n    fi\n    if [ ! -f \"$ORIGDIR/$ch.brightness\" ]; then\n      cat \"$d/brightness\" 2>/dev/null > \"$ORIGDIR/$ch.brightness\"\n    fi\n  done\n  return 0\n}\n\nrestore_leds() {\n  if [ ! -d \"$ORIGDIR\" ] && [ ! -f \"$RUNFILE\" ] && [ ! -f \"$PIDFILE\" ]; then\n    return 0\n  fi\n  for ch in $CHANNELS; do\n    d=$(led_dir \"$ch\") || continue\n    trig=\"\"\n    if [ -f \"$ORIGDIR/$ch.trigger\" ]; then\n      trig=$(tr -d '\\r\\n' < \"$ORIGDIR/$ch.trigger\" 2>/dev/null)\n    fi\n    if [ -n \"$trig\" ]; then\n      echo \"$trig\" > \"$d/trigger\" 2>/dev/null\n    else\n      echo none > \"$d/trigger\" 2>/dev/null\n    fi\n    br=\"\"\n    if [ -f \"$ORIGDIR/$ch.brightness\" ]; then\n      br=$(tr -cd '0-9' < \"$ORIGDIR/$ch.brightness\" 2>/dev/null)\n    fi\n    if [ -n \"$br\" ]; then\n      echo \"$br\" > \"$d/brightness\" 2>/dev/null\n    else\n      echo 0 > \"$d/brightness\" 2>/dev/null\n    fi\n  done\n  rm -rf \"$ORIGDIR\" 2>/dev/null\n  rm -f \"$RUNFILE\" \"$PIDFILE\" 2>/dev/null\n}\n\nstart_loop() {\n  for p in $(find_loops); do\n    echo \"rainbow already running (pid $p)\"\n    return 0\n  done\n  if [ \"$(id -u 2>/dev/null)\" != \"0\" ]; then\n    echo \"rainbow needs root\" >&2\n    return 1\n  fi\n  have=0\n  for ch in $CHANNELS; do\n    if led_dir \"$ch\" >/dev/null 2>&1; then\n      have=1\n    fi\n  done\n  if [ \"$have\" -ne 1 ]; then\n    echo \"no status LED channels found under /sys/class/leds\" >&2\n    return 1\n  fi\n  rm -f \"$RUNFILE\" \"$PIDFILE\"\n  if command -v setsid >/dev/null 2>&1; then\n    setsid sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  elif command -v nohup >/dev/null 2>&1; then\n    nohup sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  else\n    sh \"$0\" --loop < /dev/null > /dev/null 2>&1 &\n  fi\n  i=0\n  while [ \"$i\" -lt 20 ]; do\n    p=$(read_pidfile)\n    if [ -n \"$p\" ] && pid_is_loop \"$p\"; then\n      echo \"rainbow started (pid $p)\"\n      return 0\n    fi\n    sleep 0.1 2>/dev/null || sleep 1\n    i=$((i + 1))\n  done\n  echo \"rainbow loop did not start\" >&2\n  return 1\n}\n\nstop_loop() {\n  for p in $(find_loops); do\n    kill -TERM \"$p\" 2>/dev/null\n  done\n  sleep 0.2 2>/dev/null || true\n  pids=$(find_loops)\n  for p in $pids; do\n    pkill -9 -P \"$p\" 2>/dev/null\n    kill -9 \"$p\" 2>/dev/null\n  done\n  if command -v pkill >/dev/null 2>&1; then\n    pkill -9 -f '[r]ainbow\\.sh --loop' 2>/dev/null\n  fi\n  restore_leds\n  echo \"rainbow stopped\"\n  return 0\n}\n\nloop_main() {\n  existing=$(read_pidfile)\n  if [ -n \"$existing\" ] && [ \"$existing\" != \"$$\" ] && pid_is_loop \"$existing\"; then\n    exit 0\n  fi\n  echo $$ > \"$PIDFILE\"\n  touch \"$RUNFILE\"\n  trap 'rm -f \"$RUNFILE\" \"$PIDFILE\"; exit 0' TERM INT HUP\n\n  save_orig\n\n  RED_DIR=$(led_dir red)\n  GREEN_DIR=$(led_dir green)\n  BLUE_DIR=$(led_dir blue)\n\n  RED_MAX=255\n  GREEN_MAX=255\n  BLUE_MAX=255\n  if [ -n \"$RED_DIR\" ]; then\n    v=$(cat \"$RED_DIR/max_brightness\" 2>/dev/null)\n    case \"$v\" in ''|*[!0-9]*) : ;; *) RED_MAX=$v ;; esac\n    echo none > \"$RED_DIR/trigger\" 2>/dev/null\n  fi\n  if [ -n \"$GREEN_DIR\" ]; then\n    v=$(cat \"$GREEN_DIR/max_brightness\" 2>/dev/null)\n    case \"$v\" in ''|*[!0-9]*) : ;; *) GREEN_MAX=$v ;; esac\n    echo none > \"$GREEN_DIR/trigger\" 2>/dev/null\n  fi\n  if [ -n \"$BLUE_DIR\" ]; then\n    v=$(cat \"$BLUE_DIR/max_brightness\" 2>/dev/null)\n    case \"$v\" in ''|*[!0-9]*) : ;; *) BLUE_MAX=$v ;; esac\n    echo none > \"$BLUE_DIR/trigger\" 2>/dev/null\n  fi\n\n  HUE=0\n  while true; do\n    hue_to_rgb $HUE\n    if [ -n \"$RED_DIR\" ]; then\n      echo $(( R * RED_MAX / 1000 )) > \"$RED_DIR/brightness\" 2>/dev/null\n    fi\n    if [ -n \"$GREEN_DIR\" ]; then\n      echo $(( G * GREEN_MAX / 1000 )) > \"$GREEN_DIR/brightness\" 2>/dev/null\n    fi\n    if [ -n \"$BLUE_DIR\" ]; then\n      echo $(( B * BLUE_MAX / 1000 )) > \"$BLUE_DIR/brightness\" 2>/dev/null\n    fi\n    HUE=$(( (HUE + STEP) % 360 ))\n    sleep \"$TICK\" 2>/dev/null || sleep 1\n  done\n}\n\ncase \"$1\" in\n  --loop)\n    loop_main\n    exit 0\n    ;;\n  --stop)\n    stop_loop\n    exit $?\n    ;;\n  --status)\n    p=\"\"\n    for x in $(find_loops); do\n      p=\"$x\"\n      break\n    done\n    if [ -n \"$p\" ]; then\n      echo \"running (pid $p)\"\n      exit 0\n    fi\n    echo \"stopped\"\n    exit 1\n    ;;\n  \"\"|--start)\n    start_loop\n    exit $?\n    ;;\n  *)\n    echo \"usage: $0 [--start|--stop|--status]\" >&2\n    exit 2\n    ;;\nesac\n";
    static final String WIFI_AUTO = "setprop persist.adb.tcp.port 5555";

    static final class Result {
        final boolean answered;
        final boolean ok;
        final String text;

        Result(boolean z, boolean z2, String str) {
            this.ok = z;
            this.answered = z2;
            this.text = str;
        }
    }

    static final class Tweak {
        final boolean action;
        final boolean defaultOn;
        final String desc;
        final String group;
        final String id;
        final String label;
        final String off;
        final String on;
        final String run;

        Tweak(String str, String str2, String str3, String str4, boolean z, boolean z2, String str5, String str6, String str7) {
            this.id = str;
            this.label = str2;
            this.desc = str3;
            this.group = str4;
            this.action = z;
            this.defaultOn = z2;
            this.on = str5;
            this.off = str6;
            this.run = str7;
        }
    }

    private Tweaks() {
    }

    static Result action(String str) {
        Tweak tweakById = byId(str);
        return (tweakById == null || !tweakById.action) ? new Result(false, true, "Unknown bypass") : exec(tweakById.run);
    }

    static String applyEnabled(Policy policy) {
        Set<String> setTweaksApplied = policy.tweaksApplied();
        ArrayList<String> arrayList = new ArrayList();
        ArrayList<String> arrayList2 = new ArrayList();
        ArrayList<String> arrayList3 = new ArrayList();
        ArrayList<String> arrayList4 = new ArrayList();
        String strPiece = null;
        int i = 0;
        for (Tweak tweak : ALL) {
            if (tweak.action) {
                arrayList.add(piece(tweak, "run", tweak.run));
                arrayList4.add(tweak.id);
            } else if (isOn(policy, tweak)) {
                if (ensureScript(tweak)) {
                    if ("kill_switch".equals(tweak.id)) {
                        strPiece = piece(tweak, "on", tweak.on);
                    } else if ("wifi_adb".equals(tweak.id)) {
                        arrayList.add(piece(tweak, "on", WIFI_AUTO));
                    } else {
                        arrayList.add(piece(tweak, "on", tweak.on));
                    }
                    arrayList2.add(tweak.id);
                } else {
                    i++;
                }
            } else if (setTweaksApplied.contains(tweak.id)) {
                if ("kill_switch".equals(tweak.id)) {
                    strPiece = piece(tweak, "off", tweak.off);
                } else {
                    arrayList.add(piece(tweak, "off", tweak.off));
                }
                arrayList3.add(tweak.id);
            }
        }
        if (arrayList.isEmpty() && strPiece == null) {
            return i == 0 ? "" : i + " bypass helper script could not be written";
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        StringBuilder sb = new StringBuilder();
        for (String str : arrayList) {
            if (sb.length() > 0 && sb.length() + str.length() > 1800) {
                runBatch(sb.toString(), linkedHashMap);
                sb.setLength(0);
            }
            sb.append(str);
        }
        if (sb.length() > 0) {
            runBatch(sb.toString(), linkedHashMap);
        }
        if (strPiece != null) {
            runBatch(strPiece, linkedHashMap);
            if (!linkedHashMap.containsKey("kill_switch|on") && arrayList2.contains("kill_switch")) {
                Result resultExec = exec("iptables -C OUTPUT -j REJECT 2>/dev/null");
                linkedHashMap.put("kill_switch|on", Boolean.valueOf(resultExec.answered && resultExec.ok));
            }
        }
        ArrayList arrayList5 = new ArrayList();
        ArrayList arrayList6 = new ArrayList();
        ArrayList arrayList7 = new ArrayList();
        ArrayList arrayList8 = new ArrayList();
        for (String str2 : arrayList2) {
            if (Boolean.TRUE.equals(linkedHashMap.get(str2 + "|on"))) {
                arrayList5.add(str2);
            } else {
                arrayList8.add(str2);
            }
        }
        for (String str3 : arrayList3) {
            if (Boolean.TRUE.equals(linkedHashMap.get(str3 + "|off"))) {
                arrayList6.add(str3);
            } else {
                arrayList8.add(str3);
            }
        }
        for (String str4 : arrayList4) {
            if (Boolean.TRUE.equals(linkedHashMap.get(str4 + "|run"))) {
                arrayList7.add(str4);
            } else {
                arrayList8.add(str4);
            }
        }
        Iterator it = arrayList5.iterator();
        while (it.hasNext()) {
            policy.setTweakApplied((String) it.next(), true);
        }
        Iterator it2 = arrayList6.iterator();
        while (it2.hasNext()) {
            policy.setTweakApplied((String) it2.next(), false);
        }
        StringBuilder sb2 = new StringBuilder();
        if (!arrayList5.isEmpty()) {
            sb2.append(arrayList5.size()).append(arrayList5.size() == 1 ? " bypass" : " bypasses").append(" on");
        }
        if (!arrayList7.isEmpty()) {
            if (sb2.length() > 0) {
                sb2.append(", ");
            }
            sb2.append(arrayList7.size()).append(arrayList7.size() == 1 ? " action" : " actions");
        }
        if (!arrayList6.isEmpty()) {
            if (sb2.length() > 0) {
                sb2.append(", ");
            }
            sb2.append(arrayList6.size()).append(" off");
        }
        if (!arrayList8.isEmpty()) {
            if (sb2.length() > 0) {
                sb2.append(", ");
            }
            sb2.append(arrayList8.size()).append(" failed: ").append(String.join(" ", arrayList8));
        }
        if (i > 0) {
            sb2.append(" (").append(i).append(" helper script failed)");
        }
        return sb2.toString();
    }

    static Tweak byId(String str) {
        for (Tweak tweak : ALL) {
            if (tweak.id.equals(str)) {
                return tweak;
            }
        }
        return null;
    }

    private static boolean ensureScript(Tweak tweak) {
        if ("no_meta".equals(tweak.id)) {
            return writeScript(NO_META, NO_META_SCRIPT);
        }
        if ("rainbow_led".equals(tweak.id)) {
            return writeScript(RAINBOW, RAINBOW_SCRIPT);
        }
        return true;
    }

    private static Result exec(String str) {
        String strRootScript = Hider.rootScript(str + "\necho KUMPER_RC=$?\necho KUMPER_TWEAK_DONE\n");
        StringBuilder sb = new StringBuilder();
        boolean z = false;
        int i = -1;
        for (String str2 : strRootScript.split("\n")) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("KUMPER_RC=")) {
                try {
                    i = Integer.parseInt(strTrim.substring("KUMPER_RC=".length()).trim());
                } catch (NumberFormatException e) {
                    i = -1;
                }
                z = true;
            } else if (!strTrim.equals("KUMPER_TWEAK_DONE") && !strTrim.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(strTrim);
            }
        }
        String string = sb.toString();
        if (string.length() > 900) {
            string = string.substring(0, 900) + "\n(cut)";
        }
        if (z) {
            return new Result(i == 0, true, string);
        }
        if (string.isEmpty()) {
            string = "No answer from root";
        }
        return new Result(false, false, string);
    }

    static boolean isOn(Policy policy, Tweak tweak) {
        if (tweak.action) {
            return false;
        }
        return tweak.defaultOn ? !policy.tweaksOff().contains(tweak.id) : policy.tweaksOn().contains(tweak.id);
    }

    private static String piece(Tweak tweak, String str, String str2) {
        return "echo TWEAK " + tweak.id + " " + str + "\n" + str2 + "\nK_RC=$?; echo KUMPER_RES " + tweak.id + " " + str + " $K_RC\n";
    }

    private static void runBatch(String str, Map<String, Boolean> map) {
        boolean z;
        for (String str2 : Hider.rootScript(str + "echo KUMPER_TWEAK_DONE\n").split("\n")) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("KUMPER_RES ")) {
                String[] strArrSplit = strTrim.split(" ");
                if (strArrSplit.length == 4) {
                    try {
                        z = Integer.parseInt(strArrSplit[3]) == 0;
                    } catch (NumberFormatException e) {
                        z = false;
                    }
                    map.put(strArrSplit[1] + "|" + strArrSplit[2], Boolean.valueOf(z));
                }
            }
        }
    }

    static void save(Policy policy, Tweak tweak, boolean z) {
        if (tweak.defaultOn) {
            policy.setTweakOff(tweak.id, !z);
        } else {
            policy.setTweak(tweak.id, z);
        }
    }

    static Result set(String str, boolean z) {
        Tweak tweakById = byId(str);
        if (tweakById == null || tweakById.action) {
            return new Result(false, true, "Unknown bypass");
        }
        boolean zEnsureScript = ensureScript(tweakById);
        if (z && !zEnsureScript) {
            return new Result(false, true, "Could not write the helper script in /data/local/tmp/.sx7k");
        }
        Result resultExec = exec(z ? tweakById.on : tweakById.off);
        if (!"kill_switch".equals(str) || resultExec.ok) {
            return resultExec;
        }
        Result resultExec2 = exec("iptables -C OUTPUT -j REJECT 2>/dev/null");
        if (z && resultExec2.ok) {
            return new Result(true, true, "Rule is in place (checked with iptables -C)");
        }
        if (!z && resultExec2.answered && !resultExec2.ok) {
            return new Result(true, true, "Rule is gone (checked with iptables -C)");
        }
        if (z && resultExec2.answered) {
            return new Result(false, true, "Rule is not in place after the command");
        }
        return !resultExec.answered ? new Result(false, false, "No answer from root; the rule could not be checked") : resultExec;
    }

    private static boolean writeScript(String str, String str2) {
        byte[] bytes = str2.getBytes(StandardCharsets.UTF_8);
        String strEncodeToString = Base64.encodeToString(bytes, 2);
        Hider.rootScript("mkdir -p /data/local/tmp/.sx7k 2>/dev/null\nchmod 0700 /data/local/tmp/.sx7k 2>/dev/null\n: > " + str + "\necho KUMPER_TWEAK_DONE\n");
        int i = 0;
        while (i < strEncodeToString.length()) {
            StringBuilder sb = new StringBuilder();
            sb.append("B=base64\n").append("command -v base64 >/dev/null 2>&1 || B=/data/adb/kumper/busybox\n");
            int i2 = 0;
            while (i2 < 2 && i < strEncodeToString.length()) {
                int iMin = Math.min(strEncodeToString.length(), i + 1000);
                sb.append("printf '%s' '").append((CharSequence) strEncodeToString, i, iMin).append("' | $B base64 -d >> ").append(str).append(" 2>/dev/null\n");
                i2++;
                i = iMin;
            }
            sb.append("echo KUMPER_TWEAK_DONE\n");
            Hider.rootScript(sb.toString());
        }
        String[] strArrSplit = Hider.rootScript("chmod 0700 " + str + " 2>/dev/null\nwc -c < " + str + " 2>/dev/null\necho KUMPER_TWEAK_DONE\n").split("\n");
        int length = strArrSplit.length;
        for (int i3 = 0; i3 < length; i3++) {
            String strTrim = strArrSplit[i3].trim();
            if (!strTrim.isEmpty() && !strTrim.equals("KUMPER_TWEAK_DONE")) {
                try {
                    return Long.parseLong(strTrim) == ((long) bytes.length);
                } catch (NumberFormatException e) {
                }
            }
        }
        return false;
    }
}
