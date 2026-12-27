#!/bin/sh
# run by the system firewall after each reload: madixd puts its rules back
killall -HUP madixd 2>/dev/null
exit 0
