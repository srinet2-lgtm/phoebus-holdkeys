#!/bin/sh
# Start an installed Phoebus with holdkeys.jar on its class path.
#
#   PHOEBUS=/path/to/phoebus ./run_phoebus.sh [Phoebus arguments]
#
# PHOEBUS is the folder holding product-*.jar. With no arguments it opens the
# demo screen (run_demo.sh also starts the demo IOC).
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
JAR=$(ls "${PHOEBUS:?set PHOEBUS to the folder holding product-*.jar}"/product-*.jar 2>/dev/null | head -1)
[ -n "$JAR" ] || { echo "no product-*.jar in '$PHOEBUS'" >&2; exit 1; }
[ -f "$HERE/holdkeys.jar" ] || { echo "run ./build.sh $PHOEBUS/lib first" >&2; exit 1; }
[ $# -gt 0 ] || set -- -resource "file:$HERE/examples/hold_keys_demo.bob"
exec java ${JAVA_OPTS:-} -cp "$JAR:$HERE/holdkeys.jar" org.phoebus.product.Launcher "$@"
