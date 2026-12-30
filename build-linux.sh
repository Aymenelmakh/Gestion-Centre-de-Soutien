#!/bin/sh
set -eu
cd "$(dirname "$0")"
mvn -Plinux -Djavafx.platform=linux clean package
# Java accepts a shell launcher before the ZIP data in an executable JAR.
cat > target/GestionCentre-linux <<'LAUNCHER'
#!/bin/sh
set -eu
app=$(readlink -f "$0")
cd "$(dirname "$app")"
exec java -jar "$app" "$@"
exit 1
LAUNCHER
cat target/gestion-centre-soutien-1.0-SNAPSHOT.jar >> target/GestionCentre-linux
chmod +x target/GestionCentre-linux
mv target/GestionCentre-linux .
