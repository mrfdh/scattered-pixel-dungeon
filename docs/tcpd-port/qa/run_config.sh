#!/bin/bash
# usage: run_config.sh NAME CLASS ID...
S=${QA_OUT:-/tmp/spd-qa}; mkdir -p $S
D=$HOME/.local/share/.scatteredpixel/scattered-pixel-dungeon
NAME=$1; CLS=$2; shift 2
LOG=$S/game_$NAME.log
pgrep -f "Implementation-Title=io.mrfdh" >/dev/null && { echo "!! a game is already running"; exit 1; }
python3 - "$D/settings.xml" "$CLS" "$@" <<'PY'
import sys,re
p,cls,ids=sys.argv[1],sys.argv[2],[int(x) for x in sys.argv[3:]]
v=sum(1<<i for i in set(ids)); d="0123456789abcdefghijklmnopqrstuvwxyz"; s=""
while v: v,r=divmod(v,36); s=d[r]+s
x=open(p).read()
x=re.sub(r'"challenges":"[0-9a-z]*"','"challenges":"%s"'%s,x)
x=re.sub(r'<entry key="last_class">\d+</entry>','<entry key="last_class">%s</entry>'%cls,x)
open(p,'w').write(x)
PY
before=$(ls -d $D/game* 2>/dev/null)
cd /home/mrfd/repo/spd; nohup ./gradlew desktop:debug > $LOG 2>&1 &
timeout 120 bash -c 'until xdotool search --name "^Scattered Pixel Dungeon$" >/dev/null 2>&1; do sleep 1; done'; sleep 4
G=$(dirname "$0")/g.sh
alive(){ pgrep -f "Implementation-Title=io.mrfdh" >/dev/null || { echo "!! GAME DIED"; exit 1; }; }
waitlog(){ # pattern timeout
  for i in $(seq 1 ${2:-40}); do grep -qE "$1" <(tail -n +$3 $LOG) && return 0; sleep 1; done; echo "!! timeout waiting for: $1"; return 1; }
XY=(216,396 324,396 432,396 216,490 324,490 432,490); IFS=, read hx hy <<< "${XY[$CLS]}"
bright(){ $G shot _chk 50; magick $S/_chk.png -crop $3x$4+$1+$2 -scale 1x1! -format "%[fx:int(100*r)]" info:; }
until_bright(){ # x y w h  clickx clicky  -- click until region is bright (>=15)
  for t in 1 2 3 4 5 6; do $G click $5 $6; sleep 2.5; [ "$(bright $1 $2 $3 $4)" -ge 15 ] && return 0; done; echo "!! screen did not open"; $G shot ${NAME}_stuck 50; exit 1; }
sleep 6
until_bright 420 5 120 20 780 560      # title -> Games in Progress (yellow header)
until_bright 90 42 140 20 960 662      # New Game -> Choose Your Hero
$G click $hx $hy; sleep 1.5; $G shot ${NAME}_select 40; $G click 316 958
waitlog "descend to floor 1|floor 1 of" 60 1 && echo "start ok" || { $G shot ${NAME}_nostart 50; exit 1; }; sleep 2; alive; $G shot ${NAME}_f1 40
for d in "2" "5" "6" "10" "12 1" "15" "17 1" "20" "25" "26"; do
  n=$(wc -l < $LOG)
  $(dirname "$0")/dbg.sh "depth $d" 1
  f=${d%% *}
  waitlog "floor $f of" 60 $n && echo "depth $d ok" || $G shot ${NAME}_fail_${d// /_} 50
  sleep 1.5; alive; $G shot ${NAME}_d${d// /_} 30
done
# save & continue
n=$(wc -l < $LOG)
$G click 1896 38; sleep 1; $G click 958 606; sleep 3; $G click 780 560; sleep 2; $G shot ${NAME}_list 40; $G click 960 366; sleep 1.5; $G click 866 708
waitlog "return to floor 26" 60 $n && echo "reload ok"; alive; sleep 2; $G shot ${NAME}_reload 40
echo "--- exceptions:"; grep -nE "Exception|Error|^\s+at " $LOG | grep -v "pw.conf\|Unsafe\|LWJGL" | head -20
# cleanup: close game, delete the run this config created
pkill -f "Implementation-Title=io.mrfdh"; pkill -f "gradle-wrapper.jar desktop:debug"; sleep 3
for g in $(ls -d $D/game* 2>/dev/null); do echo "$before" | grep -qx "$g" || { echo "removing $g"; rm -rf "$g"; }; done
