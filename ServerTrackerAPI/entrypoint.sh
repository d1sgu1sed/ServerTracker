#!/bin/sh
set -e

if [ -S /var/run/docker.sock ]; then
    SOCK_GID=$(stat -c '%g' /var/run/docker.sock)
    CUR_GROUPS=$(id -G servertracker)
    ALREADY_IN=false
    for g in $CUR_GROUPS; do
        [ "$g" = "$SOCK_GID" ] && ALREADY_IN=true
    done
    if [ "$ALREADY_IN" = "false" ]; then
        if ! getent group "$SOCK_GID" >/dev/null 2>&1; then
            groupadd -g "$SOCK_GID" dockerhost
        fi
        GROUP_NAME=$(getent group "$SOCK_GID" | cut -d: -f1)
        usermod -aG "$GROUP_NAME" servertracker
    fi
fi

exec setpriv --reuid=servertracker --regid=nogroup --init-groups python main.py
