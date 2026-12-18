#!/bin/sh
# Start the demo IOC and the demo screen. Close the Phoebus window to stop both.
#
#   PHOEBUS=/path/to/phoebus ./run_demo.sh
#
# PHOEBUS     folder holding product-*.jar
# SOFTIOC     softIoc program (default: softIoc from the PATH)
# DEMO_PORT   Channel Access port (default 5196, so other IOCs are not touched)
cd "$(dirname "$0")" || exit 1
: "${PHOEBUS:?set PHOEBUS to the folder holding product-*.jar}"
PORT=${DEMO_PORT:-5196}
[ -f holdkeys.jar ] || ./build.sh "$PHOEBUS/lib" || exit 1
T=$(mktemp -d "${TMPDIR:-/tmp}/holdkeys_demo.XXXXXX") || exit 1
# A fresh home folder: no saved Phoebus window layout is reopened, and yours is not changed.
JAVA_OPTS="${JAVA_OPTS:-} -Duser.home=$T"; export JAVA_OPTS
cat > "$T/demo.ini" <<INI
org.phoebus.pv/default=ca
org.phoebus.pv.ca/addr_list=127.0.0.1:$PORT
org.phoebus.pv.ca/auto_addr_list=false
INI
EPICS_CA_SERVER_PORT=$PORT EPICS_CAS_INTF_ADDR_LIST=127.0.0.1 \
EPICS_PVAS_INTF_ADDR_LIST=127.0.0.1 EPICS_PVAS_SERVER_PORT=$((PORT + 1)) EPICS_PVAS_BROADCAST_PORT=$((PORT + 2)) \
    "${SOFTIOC:-softIoc}" -S -m P=HKDEMO: -d examples/hold_keys_demo.db > "$T/ioc.log" 2>&1 &
IOC=$!
trap 'kill $IOC 2>/dev/null' EXIT
trap 'exit 130' INT TERM
sleep 1
kill -0 $IOC 2>/dev/null || { echo "the demo IOC did not start:" >&2; cat "$T/ioc.log" >&2; exit 1; }
echo "Opening the demo screen. Close its window to stop the demo. Logs: $T"
./run_phoebus.sh -settings "$T/demo.ini" -resource "file:$PWD/examples/hold_keys_demo.bob" > "$T/phoebus.log" 2>&1
