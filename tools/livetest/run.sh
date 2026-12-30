#!/bin/bash
# Plays the plugin on a throwaway Paper server with network bots. Needs JDK 25, run/paper.jar and an accepted EULA in run/eula.txt.
# Both parts run at once. To repeat only one of them: tools/livetest/run.sh 2
set -e
cd "$(dirname "$0")/../.."
PARTS="${*:-1 2}"
JAVA="${JAVA_HOME:?set JAVA_HOME to a JDK 25}/bin"
[ -f run/paper.jar ] && grep -q eula=true run/eula.txt || { echo "Put paper.jar and an accepted eula.txt into run/ first"; exit 1; }
JAR=$(ls build/libs/OmnessVoidFishing-*.jar | grep -v ResourcePack)
[ -d run/versions ] || (cd run && "$JAVA/java" -Dpaperclip.patchonly=true -jar paper.jar)
rm -rf run/livetest; C=run/livetest/classes; mkdir -p $C
CP="$JAR:$(find run/versions run/libraries -name '*.jar' | tr '\n' ':')"
"$JAVA/javac" -proc:none -nowarn -cp "$CP" -d $C tools/livetest/*.java
cp tools/livetest/plugin.yml $C; "$JAVA/jar" cf run/livetest/livetest.jar -C $C .

play() { # part, port
  local S=run/livetest/part$1; mkdir -p $S/plugins/OmnessVoidFishing
  cp "$JAR" run/livetest/livetest.jar $S/plugins/; cp run/eula.txt $S/; ln -s ../../libraries ../../versions ../../cache $S/
  # Bites come faster so the run stays short.
  sed 's/bite-delay-ms: .*/bite-delay-ms: { min: 500, max: 700 }/' src/main/resources/balance.yml > $S/plugins/OmnessVoidFishing/balance.yml
  cat > $S/server.properties <<P
online-mode=false
white-list=false
enforce-whitelist=false
server-ip=127.0.0.1
server-port=$2
level-type=minecraft\\:flat
generator-settings={"layers"\\:[{"block"\\:"minecraft\\:air","height"\\:1}],"biome"\\:"minecraft\\:the_void"}
generate-structures=false
view-distance=4
simulation-distance=4
network-compression-threshold=-1
P
  (cd $S && timeout 280 "$JAVA/java" -Xmx2G -Dlivetest.part=$1 -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -jar ../../paper.jar nogui > server.log 2>&1 < /dev/null) || true
}
LOGS=""
for part in $PARTS; do play "$part" $((25598 + part)) & LOGS="$LOGS run/livetest/part$part/server.log"; done; wait
grep -ah LIVETEST $LOGS
echo "--- warnings"; grep -ahE 'WARN|ERROR|Exception|^\s+at com.omness' $LOGS | grep -avE 'OFFLINE|authenticate|without internet|online-mode' || true
[ "$(cat $LOGS | grep -ac 'LIVETEST DONE.*failed=0')" = "$(echo $PARTS | wc -w)" ]
