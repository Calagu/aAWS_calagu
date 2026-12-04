#!/usr/bin/env bash
# aJWT (en la INSTANCIA): añade a /etc/biblioteca/biblioteca.env las variables nuevas.
# El secreto JWT se GENERA aqui (openssl rand -base64 48) y nunca se escribe en pantalla ni en el repositorio.
# La contraseña del bibliotecario se pide por teclado. Se puede repetir: sustituye las lineas aJWT anteriores.
set -euo pipefail
FICHERO=/etc/biblioteca/biblioteca.env
sudo test -f "$FICHERO" || { echo "No existe $FICHERO (¿has hecho ya el despliegue de aAWS?)"; exit 1; }

read -rsp "Contraseña del bibliotecario (sin espacios ni comillas ni \\ \$ #): " CLAVE; echo
read -rsp "Repítela: " CLAVE2; echo
[ "$CLAVE" = "$CLAVE2" ] || { echo "No coinciden."; exit 1; }
[ "${#CLAVE}" -ge 8 ] || { echo "Usa al menos 8 caracteres."; exit 1; }
case "$CLAVE" in *[[:space:]\"\'\\\$#]*) echo "Contiene un caracter no permitido en biblioteca.env."; exit 1;; esac

SECRETO=$(openssl rand -base64 48)        # 64 caracteres = 64 bytes (>= 32 exigidos)
sudo sed -i '/^BIBLIOTECA_JWT_/d;/^BIBLIOTECA_BIBLIOTECARIO_/d' "$FICHERO"
{
  echo "BIBLIOTECA_JWT_SECRETO=${SECRETO}"
  echo "BIBLIOTECA_JWT_MINUTOS=30"
  echo "BIBLIOTECA_BIBLIOTECARIO_EMAIL=bibliotecario@biblioteca.local"
  echo "BIBLIOTECA_BIBLIOTECARIO_PASSWORD=${CLAVE}"
} | sudo tee -a "$FICHERO" >/dev/null
unset CLAVE CLAVE2 SECRETO
sudo chown root:root "$FICHERO"
sudo chmod 600 "$FICHERO"
echo "Variables añadidas. Comprobación (solo los NOMBRES, sin valores):"
sudo sed 's/=.*/=…/' "$FICHERO"
