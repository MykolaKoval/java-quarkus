#!/bin/bash
# mvnw-sandbox.sh - ./mvnw з підтримкою proxy із HTTPS_PROXY.
#
# Sandbox Claude Code пускає мережу тільки через локальний proxy і передає його
# у HTTPS_PROXY. Maven цю змінну не читає, тому генеруємо тимчасовий settings.xml.
# Без HTTPS_PROXY (термінал, devcontainer) це звичайний ./mvnw.

set -euo pipefail

cd "$(dirname "$0")/.."

proxy="${HTTPS_PROXY:-${https_proxy:-}}"
if [ -z "$proxy" ]; then
  exec ./mvnw -B "$@"
fi

# http://user:password@host:port/ -> окремі частини
address="${proxy#*://}"
address="${address%/}"
credentials=""
if [[ "$address" == *@* ]]; then
  credentials="${address%@*}"
  address="${address##*@}"
fi

xml_escape() {
  printf '%s' "$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g'
}

# JVM не читає TMPDIR, а системний tmp у sandbox закритий для запису.
# JAVA_TOOL_OPTIONS успадковують і forked JVM з тестами.
if [ -n "${TMPDIR:-}" ]; then
  export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Djava.io.tmpdir=${TMPDIR%/}"
fi

# Файл містить пароль proxy: права тільки для власника, видаляється після build
umask 077
settings=$(mktemp "${TMPDIR:-/tmp}/mvn-proxy.XXXXXX")
trap 'rm -f "$settings"' EXIT

{
  echo '<settings><proxies><proxy>'
  echo '<id>env</id><active>true</active><protocol>http</protocol>'
  echo "<host>$(xml_escape "${address%:*}")</host><port>${address##*:}</port>"
  if [ -n "$credentials" ]; then
    echo "<username>$(xml_escape "${credentials%%:*}")</username>"
    echo "<password>$(xml_escape "${credentials#*:}")</password>"
  fi
  echo '<nonProxyHosts>localhost|127.0.0.1</nonProxyHosts>'
  echo '</proxy></proxies></settings>'
} > "$settings"

./mvnw -B -gs "$settings" "$@"
