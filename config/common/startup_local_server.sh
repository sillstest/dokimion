#!/bin/bash

# $1 - SERVER_NO

cd /home/bob/dokimion

#/usr/bin/java -Xmx256m -XX:MetaspaceSize=128m -Dmail.debug=true -Xbootclasspath/a:/etc/dokimion -jar /home/bob/dokimion/assembly/target/lib/dokimion-server.jar /home/bob/dokimion/assembly/target/quack.war 

# Spring 6 / Jetty 12 need Java 17+, and /usr/bin/java on these hosts may be JDK 11. Prefer a
# system-wide JDK 21 (config/common/install_jdk21.sh installs it at /opt/jdk-21), or override by
# exporting JAVA_BIN. No fallback to /usr/bin/java: JDK 11 cannot run this server.
# The '#!/bin/bash -x' trace logs which binary was chosen.
if [ -z "$JAVA_BIN" ]; then
  for c in /opt/jdk-21/bin/java \
           /usr/lib/jvm/temurin-21-jdk-amd64/bin/java \
           /usr/lib/jvm/java-21-openjdk-amd64/bin/java; do
    [ -x "$c" ] && JAVA_BIN="$c" && break
  done
fi
if [ -z "$JAVA_BIN" ]; then
  echo "ERROR: no JDK 21 found; run config/common/install_jdk21.sh or export JAVA_BIN" >&2
  exit 1
fi

"$JAVA_BIN" -Xmx256m -XX:MetaspaceSize=128m -Dmail.debug=true -Xbootclasspath/a:/etc/dokimion -jar /home/bob/dokimion/assembly/target/lib/dokimion-server.jar /home/bob/dokimion/assembly/target/quack.war | awk -v SERVER_NO=$1 '{printf "dokimion_server_" SERVER_NO; print $0}' | logger -p user.info




