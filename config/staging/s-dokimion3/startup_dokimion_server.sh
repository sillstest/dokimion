#!/bin/bash -x


cd /home/dokimion/dokimion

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

"$JAVA_BIN" -Dcom.management.jmx.remote.host=0.0.0.0 -Dcom.sun.management.jmxremote.registry.ssl=false -Djava.rmi.server.hostname=10.3.0.236 -Dcom.sun.management.jmxremote -Dcom.sun.management.jmxremote.port=12345 -Dcom.sun.management.jmxremote.rmi.port=12345 -Dcom.sun.management.jmxremote.authenticate=false -Dcom.sun.management.jmxremote.ssl=false -Dspring.hazelcast.enable=false -Xss512k -XX:+UseParallelGC -XX:-UseCompressedOops -Xmx1000m -XX:+HeapDumpOnOutOfMemoryError -XX:MetaspaceSize=3000m -XX:MaxMetaspaceSize=11000m -Dmail.debug=true -Xbootclasspath/a:/etc/dokimion -jar /home/dokimion/dokimion/dokimion-server.jar /home/dokimion/dokimion/dokimion.war | awk -v SERVER_NO=$1 '{printf "dokimion_server_" SERVER_NO; print $0}' | logger -p user.info



