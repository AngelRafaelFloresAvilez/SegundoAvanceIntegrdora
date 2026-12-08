#!/bin/bash
# Corre Stock Stone en esta Mac: Oracle Free (contenedor Docker en Colima) + Tomcat 10.1 (Homebrew).
# Lo usa la tarea "Stock Stone: correr" de VS Code (Terminal > Run Task...).
set -e
cd "$(dirname "$0")/.."

TOMCAT_HOME=/opt/homebrew/opt/tomcat@10/libexec
BASE="$PWD/.tomcat"

echo ">> Oracle"
colima status >/dev/null 2>&1 || colima start
docker start stockstone-oracle >/dev/null
until docker exec stockstone-oracle healthcheck.sh >/dev/null 2>&1; do echo "   esperando a Oracle..."; sleep 5; done

echo ">> Compilando"
mvn -q clean package

echo ">> Desplegando en Tomcat 10.1 (contexto /)"
mkdir -p "$BASE"/{conf,logs,temp,webapps,work}
cp -n "$TOMCAT_HOME"/conf/* "$BASE/conf/" 2>/dev/null || true
rm -rf "$BASE/webapps/ROOT" "$BASE/webapps/ROOT.war" "$BASE/work/Catalina"
cp target/SegundoAvanceIntegrdora-1.0-SNAPSHOT.war "$BASE/webapps/ROOT.war"

export STOCKSTONE_BD_URL="jdbc:oracle:thin:@//localhost:1521/FREEPDB1"
export CATALINA_BASE="$BASE"
echo ">> Abriendo http://localhost:8080/  (Ctrl+C para detener)"
( sleep 6; open http://localhost:8080/ ) &
exec "$TOMCAT_HOME/bin/catalina.sh" run
