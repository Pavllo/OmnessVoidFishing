#!/bin/bash
# Builds the Olujni arhipelag map on a throwaway Paper server, checks it and packs it into run/archipelago/out.
# Needs Python 3, zip, JDK 25, run/paper.jar and an accepted EULA in run/eula.txt.
set -e; export PYTHONDONTWRITEBYTECODE=1
cd "$(dirname "$0")/../.."
JAVA="${JAVA_HOME:?set JAVA_HOME to a JDK 25}/bin/java"; T=tools/archipelago; M=run/archipelago; export MAP_DIR="$PWD/$M"
[ -f run/paper.jar ] && grep -q eula=true run/eula.txt || { echo "Put paper.jar and an accepted eula.txt into run/ first"; exit 1; }
[ -d run/versions ] || (cd run && "$JAVA" -Dpaperclip.patchonly=true -jar paper.jar)
rm -rf run/archipelago; mkdir -p $M/server/world/datapacks/archipelago/data $M/out

start() { # folder, port, world, more server.properties lines
  local S=$M/$1; cp run/eula.txt $S/; ln -s ../../libraries ../../versions ../../cache $S/
  cat > $S/server.properties <<P
online-mode=false
server-ip=127.0.0.1
server-port=$2
level-name=$3
max-tick-time=-1
pause-when-empty-seconds=-1
view-distance=4
simulation-distance=4
$4
P
  LOG=$S/server.log; : > $LOG; mkfifo $M/console; exec 3<> $M/console
  (cd $S && exec timeout 900 "$JAVA" -Xmx3G -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar ../../paper.jar nogui < ../console > server.log 2>&1 3>&-) & SERVER=$!
  await 'Done ('
}
await() { for _ in $(seq 240); do grep -qaF "$1" $LOG && return; sleep .5; done; echo "No '$1' in $LOG"; kill $SERVER; exit 1; }
run() { STEP=$((STEP+1)); printf '%s\n' "$@" "say step $STEP done" >&3; await "step $STEP done"; }
stop() { echo stop >&3; wait $SERVER; exec 3>&-; mv $M/console $M/console.$STEP; }

echo "== blocks"
CP=$(find "$PWD/run/versions" "$PWD/run/libraries" -name '*.jar' | tr '\n' ':')
(cd $M && "$JAVA" -cp "$CP" net.minecraft.data.Main --reports --output data > data.log 2>&1)
JOBS=(); for part in red yellow green blue center sky; do python3 $T/build.py $part & JOBS+=($!); done; for j in "${JOBS[@]}"; do wait $j; done
python3 $T/build.py bridges; python3 $T/leaks.py

echo "== world"
echo '{"pack":{"description":"Olujni arhipelag","min_format":129,"max_format":129}}' > $M/server/world/datapacks/archipelago/pack.mcmeta
start server 25598 world 'level-type=minecraft\:flat
generator-settings={"layers"\:[{"block"\:"minecraft\:air","height"\:1}],"biome"\:"minecraft\:the_void"}
generate-structures=false'
run "gamerule max_command_sequence_length 10000000" "gamerule send_command_feedback false" "gamerule advance_time false" "gamerule advance_weather false" \
  "gamerule random_tick_speed 0" "gamerule fire_spread_radius_around_player 0" "gamerule spawn_mobs false" "time set 6000" "setworldspawn 0 101 -79" "forceload add -128 -128 127 127"
python3 $T/push.py sky,red,yellow,green,blue,center,bridges; run
python3 $T/finish.py; run "minecraft:reload" "function archipelago:refill_chests" "tick sprint 1500"
await 'Sprint completed'; run "save-all flush" # the falls have reached their basins
python3 $T/verify.py
run "function archipelago:bridges_off" "save-all flush"
python3 $T/schem.py
run "forceload remove all" "function archipelago:load" "difficulty normal" "defaultgamemode survival" "save-all flush"; stop

echo "== package"
S=$M/server/world; W=$M/pack/OlujniArhipelag; mkdir -p $W/dimensions/minecraft $W/datapacks/archipelago/data $M/check
cp -r $S/level.dat $S/data $W/; cp -r $S/dimensions/minecraft/overworld $W/dimensions/minecraft/
cp $S/datapacks/archipelago/pack.mcmeta $W/datapacks/archipelago/; cp -r $S/datapacks/archipelago/data/{archipelago,minecraft} $W/datapacks/archipelago/data/
(cd $M/pack && zip -qr ../out/OlujniArhipelag-world.zip OlujniArhipelag); (cd $M/check && unzip -q ../out/OlujniArhipelag-world.zip)
start check 25599 OlujniArhipelag # default settings, like on another server
run "forceload add 1600 1600"; sleep 2; run "execute if block 1600 -63 1600 air run say outside is void"
run "function archipelago:bridges" "gamerule random_tick_speed" "gamerule fire_spread_radius_around_player"; sleep 6; run "save-all flush"; stop
grep -qa "outside is void" $LOG || { echo "The world outside the map is not void"; exit 1; }
[ "$(grep -acE '(random_tick_speed|fire_spread_radius_around_player) is currently set to 0' $LOG)" = 2 ] || { echo "Game rules were not kept"; grep -a gamerule -i $LOG; exit 1; }
python3 $T/check_package.py $M/check/OlujniArhipelag
ls -l $M/out
