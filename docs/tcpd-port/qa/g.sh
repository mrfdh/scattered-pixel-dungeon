#!/bin/bash
# usage: g.sh click X Y | key KEYS | type TEXT | shot NAME [scale]
W=$(xdotool search --onlyvisible --name "^Scattered Pixel Dungeon$" | tail -1)
D=${QA_OUT:-/tmp/spd-qa}; mkdir -p $D
case "$1" in
  click) xdotool windowactivate --sync $W 2>/dev/null; xdotool mousemove --sync $2 $3; sleep 0.1; xdotool mousedown 1; sleep 0.12; xdotool mouseup 1 ;;
  key) shift; xdotool windowactivate --sync $W 2>/dev/null; xdotool key "$@" ;;
  type) shift; xdotool windowactivate --sync $W 2>/dev/null; xdotool type --delay 40 "$*" ;;
  shot) cd $D; for i in 1 2 3 4 5; do import -window $W png:$2.png 2>/dev/null && break; sleep 0.3; done; magick $2.png -resize ${3:-50}% $2.png ;;
esac
