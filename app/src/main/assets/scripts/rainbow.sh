#!/system/bin/sh
# Rainbow LED: smoothly cycles the status LED RGB channels. --stop kills the
# loop and restores the LED triggers and brightness captured when it started.
RUNFILE=/dev/.fsh_rainbowled_running
PIDFILE=/dev/.rainbowled.pid
ORIGDIR=/dev/.fsh_rainbowled_orig
CHANNELS="red green blue"
STEP=6
TICK=0.05

led_dir() {
  for d in "/sys/class/leds/$1" "/sys/class/leds/led:$1" "/sys/class/leds/led:$1-color"; do
    if [ -d "$d" ]; then
      echo "$d"
      return 0
    fi
  done
  return 1
}

read_pidfile() {
  [ -f "$PIDFILE" ] || return 1
  p=$(tr -cd '0-9' < "$PIDFILE" 2>/dev/null)
  [ -n "$p" ] || return 1
  echo "$p"
}

pid_is_loop() {
  p="$1"
  case "$p" in ''|*[!0-9]*) return 1 ;; esac
  kill -0 "$p" 2>/dev/null || return 1
  tr '\0' ' ' < "/proc/$p/cmdline" 2>/dev/null | grep -q 'rainbow\.sh'
}

find_loops() {
  seen=""
  if [ -f "$PIDFILE" ]; then
    p=$(read_pidfile)
    if [ -n "$p" ] && pid_is_loop "$p"; then
      echo "$p"
      seen=" $p "
    fi
  fi
  if command -v pgrep >/dev/null 2>&1; then
    for p in $(pgrep -f '[r]ainbow\.sh --loop' 2>/dev/null); do
      case "$seen" in *" $p "*) continue ;; esac
      pid_is_loop "$p" || continue
      echo "$p"
      seen="$seen$p "
    done
  fi
}

hue_to_rgb() {
  h=$1
  i=$(( (h / 60) % 6 ))
  f=$(( h * 1000 / 60 - i * 1000 ))
  q=$(( 1000 - f ))
  case $i in
    0) R=1000; G=$f;   B=0 ;;
    1) R=$q;   G=1000; B=0 ;;
    2) R=0;    G=1000; B=$f ;;
    3) R=0;    G=$q;   B=1000 ;;
    4) R=$f;   G=0;    B=1000 ;;
    5) R=1000; G=0;    B=$q ;;
  esac
}

save_orig() {
  mkdir -p "$ORIGDIR" 2>/dev/null || return 1
  for ch in $CHANNELS; do
    d=$(led_dir "$ch") || continue
    if [ ! -f "$ORIGDIR/$ch.trigger" ]; then
      raw=$(cat "$d/trigger" 2>/dev/null)
      active=$(printf '%s\n' "$raw" | tr ' ' '\n' | sed -n 's/^\[\(.*\)\]$/\1/p' | head -n 1)
      if [ -z "$active" ]; then
        active=$(printf '%s' "$raw" | tr ' ' '\n' | head -n 1)
      fi
      [ -n "$active" ] || active=none
      printf '%s\n' "$active" > "$ORIGDIR/$ch.trigger"
    fi
    if [ ! -f "$ORIGDIR/$ch.brightness" ]; then
      cat "$d/brightness" 2>/dev/null > "$ORIGDIR/$ch.brightness"
    fi
  done
  return 0
}

restore_leds() {
  if [ ! -d "$ORIGDIR" ] && [ ! -f "$RUNFILE" ] && [ ! -f "$PIDFILE" ]; then
    return 0
  fi
  for ch in $CHANNELS; do
    d=$(led_dir "$ch") || continue
    trig=""
    if [ -f "$ORIGDIR/$ch.trigger" ]; then
      trig=$(tr -d '\r\n' < "$ORIGDIR/$ch.trigger" 2>/dev/null)
    fi
    if [ -n "$trig" ]; then
      echo "$trig" > "$d/trigger" 2>/dev/null
    else
      echo none > "$d/trigger" 2>/dev/null
    fi
    br=""
    if [ -f "$ORIGDIR/$ch.brightness" ]; then
      br=$(tr -cd '0-9' < "$ORIGDIR/$ch.brightness" 2>/dev/null)
    fi
    if [ -n "$br" ]; then
      echo "$br" > "$d/brightness" 2>/dev/null
    else
      echo 0 > "$d/brightness" 2>/dev/null
    fi
  done
  rm -rf "$ORIGDIR" 2>/dev/null
  rm -f "$RUNFILE" "$PIDFILE" 2>/dev/null
}

start_loop() {
  for p in $(find_loops); do
    echo "rainbow already running (pid $p)"
    return 0
  done
  if [ "$(id -u 2>/dev/null)" != "0" ]; then
    echo "rainbow needs root" >&2
    return 1
  fi
  have=0
  for ch in $CHANNELS; do
    if led_dir "$ch" >/dev/null 2>&1; then
      have=1
    fi
  done
  if [ "$have" -ne 1 ]; then
    echo "no status LED channels found under /sys/class/leds" >&2
    return 1
  fi
  rm -f "$RUNFILE" "$PIDFILE"
  if command -v setsid >/dev/null 2>&1; then
    setsid sh "$0" --loop < /dev/null > /dev/null 2>&1 &
  elif command -v nohup >/dev/null 2>&1; then
    nohup sh "$0" --loop < /dev/null > /dev/null 2>&1 &
  else
    sh "$0" --loop < /dev/null > /dev/null 2>&1 &
  fi
  i=0
  while [ "$i" -lt 20 ]; do
    p=$(read_pidfile)
    if [ -n "$p" ] && pid_is_loop "$p"; then
      echo "rainbow started (pid $p)"
      return 0
    fi
    sleep 0.1 2>/dev/null || sleep 1
    i=$((i + 1))
  done
  echo "rainbow loop did not start" >&2
  return 1
}

stop_loop() {
  for p in $(find_loops); do
    kill -TERM "$p" 2>/dev/null
  done
  sleep 0.2 2>/dev/null || true
  pids=$(find_loops)
  for p in $pids; do
    pkill -9 -P "$p" 2>/dev/null
    kill -9 "$p" 2>/dev/null
  done
  if command -v pkill >/dev/null 2>&1; then
    pkill -9 -f '[r]ainbow\.sh --loop' 2>/dev/null
  fi
  restore_leds
  echo "rainbow stopped"
  return 0
}

loop_main() {
  existing=$(read_pidfile)
  if [ -n "$existing" ] && [ "$existing" != "$$" ] && pid_is_loop "$existing"; then
    exit 0
  fi
  echo $$ > "$PIDFILE"
  touch "$RUNFILE"
  trap 'rm -f "$RUNFILE" "$PIDFILE"; exit 0' TERM INT HUP

  save_orig

  RED_DIR=$(led_dir red)
  GREEN_DIR=$(led_dir green)
  BLUE_DIR=$(led_dir blue)

  RED_MAX=255
  GREEN_MAX=255
  BLUE_MAX=255
  if [ -n "$RED_DIR" ]; then
    v=$(cat "$RED_DIR/max_brightness" 2>/dev/null)
    case "$v" in ''|*[!0-9]*) : ;; *) RED_MAX=$v ;; esac
    echo none > "$RED_DIR/trigger" 2>/dev/null
  fi
  if [ -n "$GREEN_DIR" ]; then
    v=$(cat "$GREEN_DIR/max_brightness" 2>/dev/null)
    case "$v" in ''|*[!0-9]*) : ;; *) GREEN_MAX=$v ;; esac
    echo none > "$GREEN_DIR/trigger" 2>/dev/null
  fi
  if [ -n "$BLUE_DIR" ]; then
    v=$(cat "$BLUE_DIR/max_brightness" 2>/dev/null)
    case "$v" in ''|*[!0-9]*) : ;; *) BLUE_MAX=$v ;; esac
    echo none > "$BLUE_DIR/trigger" 2>/dev/null
  fi

  HUE=0
  while true; do
    hue_to_rgb $HUE
    if [ -n "$RED_DIR" ]; then
      echo $(( R * RED_MAX / 1000 )) > "$RED_DIR/brightness" 2>/dev/null
    fi
    if [ -n "$GREEN_DIR" ]; then
      echo $(( G * GREEN_MAX / 1000 )) > "$GREEN_DIR/brightness" 2>/dev/null
    fi
    if [ -n "$BLUE_DIR" ]; then
      echo $(( B * BLUE_MAX / 1000 )) > "$BLUE_DIR/brightness" 2>/dev/null
    fi
    HUE=$(( (HUE + STEP) % 360 ))
    sleep "$TICK" 2>/dev/null || sleep 1
  done
}

case "$1" in
  --loop)
    loop_main
    exit 0
    ;;
  --stop)
    stop_loop
    exit $?
    ;;
  --status)
    p=""
    for x in $(find_loops); do
      p="$x"
      break
    done
    if [ -n "$p" ]; then
      echo "running (pid $p)"
      exit 0
    fi
    echo "stopped"
    exit 1
    ;;
  ""|--start)
    start_loop
    exit $?
    ;;
  *)
    echo "usage: $0 [--start|--stop|--status]" >&2
    exit 2
    ;;
esac
