#!/bin/sh
set -eu

mkdir -p /lab-host-key /lab-ssh/keys /lab-ssh/mux /root/.ssh /run/sshd /data/coolify
key=/lab-host-key/id.root@host.docker.internal
if [ ! -f "$key" ]; then
    for candidate in /lab-ssh/keys/ssh_key@*; do
        if [ -f "$candidate" ] && ssh-keygen -y -f "$candidate" >/dev/null 2>&1; then
            cp "$candidate" "$key"
            break
        fi
    done
    if [ ! -f "$key" ]; then
        ssh-keygen -q -t ed25519 -N '' -C coolify4j-local-validation -f "$key"
    fi
fi
ssh-keygen -y -f "$key" > /root/.ssh/authorized_keys
cp "$key" /lab-ssh/keys/id.root@host.docker.internal
chmod 700 /root/.ssh
chmod 600 /root/.ssh/authorized_keys "$key"
chmod 600 /lab-ssh/keys/id.root@host.docker.internal
chown 9999:9999 /lab-ssh /lab-ssh/keys /lab-ssh/mux /lab-ssh/keys/id.root@host.docker.internal \
    /data/coolify /data/coolify/applications /data/coolify/databases /data/coolify/services \
    /data/coolify/backups /data/coolify/images
ssh-keygen -A >/dev/null
host_key=/lab-host-key/ssh_host_ed25519_key
if [ ! -f "$host_key" ]; then
    ssh-keygen -q -t ed25519 -N '' -f "$host_key"
fi
/usr/sbin/sshd -h "$host_key" -o PasswordAuthentication=no \
    -o KbdInteractiveAuthentication=no -o PermitRootLogin=prohibit-password

/usr/local/bin/dockerd-entrypoint.sh dockerd --host=unix:///var/run/docker.sock &
daemon_pid=$!
trap 'kill -TERM "$daemon_pid" 2>/dev/null || true' TERM INT
while ! docker info >/dev/null 2>&1; do
    if ! kill -0 "$daemon_pid" 2>/dev/null; then
        exit 1
    fi
    sleep 1
done
if ! docker network inspect coolify >/dev/null 2>&1; then
    docker network create --attachable coolify >/dev/null
fi
touch /tmp/lab-ready
wait "$daemon_pid"
