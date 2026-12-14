#!/bin/bash
cd "$(dirname "$0")" || exit 1

read -r -p "IP сервера: " host_ip
[ -n "$host_ip" ] || exit 0

exec /usr/bin/sudo -k HOST_IP="$host_ip" \
    "$PWD/LanAgent.app/Contents/MacOS/LanAgent"