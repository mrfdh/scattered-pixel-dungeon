#!/bin/bash
S=${QA_OUT:-/tmp/spd-qa}; mkdir -p $S
$(dirname "$0")/g.sh click 1770 956; sleep 1.2
$(dirname "$0")/g.sh click 1780 1028; sleep 1.5
$(dirname "$0")/g.sh type "$1"; sleep 0.5
$(dirname "$0")/g.sh click 1448 624; sleep ${2:-6}
