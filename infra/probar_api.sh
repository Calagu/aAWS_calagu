#!/usr/bin/env bash
# ============================================================================
#  Comprobaciones de la API y de la VARIANTE 1 (maximo 3 prestamos, 14 dias, informe mas-prestados)
#  ADAPTADO A aJWT: ahora la API exige token, asi que el script inicia sesion como BIBLIOTECARIO y
#  manda "Authorization: Bearer <token>" en las operaciones protegidas. Incluye las tres comprobaciones
#  propias de la variante 1 de aJWT: duracion del token (30 min), politica de contrasenas
#  (8 caracteres y un digito) e informe publico.
#
#  Uso:  BIB_EMAIL=... BIB_PASSWORD=... bash probar_api.sh http://127.0.0.1:8080 calagu
#  Requiere curl, jq y date de GNU (en la instancia: sudo apt install -y jq).
# ============================================================================
BASE="${1:-http://127.0.0.1:8080}"
ALUMNO="${2:-calagu}"
BIB_EMAIL="${BIB_EMAIL:?Define BIB_EMAIL con el email del bibliotecario}"
BIB_PASSWORD="${BIB_PASSWORD:?Define BIB_PASSWORD con su contraseña}"
MAXIMO=3
DIAS=14
MINUTOS=30        # duracion del token de la variante 1
OK=0
FALLO=0
TMP=$(mktemp)
trap 'rm -f "$TMP" "$TMP.h"' EXIT

comprobar() {   # descripcion esperado obtenido
    if [ "$2" = "$3" ]; then
        echo "  OK    $1"; OK=$((OK + 1))
    else
        echo "  FALLA $1 (esperado: $2, obtenido: $3)"; FALLO=$((FALLO + 1))
    fi
}

# http METODO RUTA [CUERPO] -> imprime el codigo HTTP; cuerpo en $TMP, cabeceras en $TMP.h
# Manda el token del bibliotecario si ya se ha obtenido ($TOKEN); con TOKEN vacio va sin credenciales.
http() {
    local args=(-s -o "$TMP" -D "$TMP.h" -w '%{http_code}' -X "$1" "$BASE$2")
    [ -n "${TOKEN:-}" ] && args+=(-H "Authorization: Bearer $TOKEN")
    [ -n "${3:-}" ] && args+=(-H 'Content-Type: application/json' --data "$3")
    curl "${args[@]}"
}

# http_publico METODO RUTA [CUERPO] -> igual, pero SIEMPRE sin token
http_publico() { local t="${TOKEN:-}"; TOKEN=""; local c; c=$(http "$@"); TOKEN="$t"; echo "$c"; }

cabecera_alumno() { grep -i '^x-alumno:' "$TMP.h" | tr -d '\r' | awk '{print $2}'; }

# carga_token TOKEN -> imprime la carga util (payload) del JWT decodificada
carga_token() {
    local p; p=$(echo "$1" | cut -d. -f2 | tr '_-' '/+')
    while [ $(( ${#p} % 4 )) -ne 0 ]; do p="$p="; done
    echo "$p" | base64 -d 2>/dev/null
}

echo "== Inicio de sesion como BIBLIOTECARIO =="
TOKEN=""
cod=$(http POST /api/auth/login "{\"email\":\"$BIB_EMAIL\",\"password\":\"$BIB_PASSWORD\"}")
comprobar "login del bibliotecario -> 200" 200 "$cod"
TOKEN=$(jq -r '.token // empty' "$TMP")
[ -z "$TOKEN" ] && { echo "Sin token: no se puede seguir."; exit 1; }
TOKEN_BIB="$TOKEN"

echo "== Datos de prueba =="
SUF=$(date +%s)
http POST /api/autores "{\"nombre\":\"Autor variante $SUF\",\"nacionalidad\":\"Prueba\",\"anioNacimiento\":1950}" > /dev/null
AUTOR=$(jq -r .id "$TMP")
LIBROS=()
for i in 1 2 3 4; do
    ISBN=$(printf '9%012d' $((SUF * 10 + i)))
    http POST /api/libros "{\"isbn\":\"$ISBN\",\"titulo\":\"Libro variante $SUF-$i\",\"anioPublicacion\":2000,\"genero\":\"Prueba\",\"ejemplares\":5,\"autorId\":$AUTOR}" > /dev/null
    LIBROS+=("$(jq -r .id "$TMP")")
done
http POST /api/socios "{\"nombre\":\"Socio variante $SUF\",\"email\":\"variante$SUF@example.com\"}" > /dev/null
SOCIO=$(jq -r .id "$TMP")
echo "  autor=$AUTOR libros=${LIBROS[*]} socio=$SOCIO"

echo "== 1. Limite de prestamos abiertos de la variante ($MAXIMO) =="
PRESTAMOS=()
for i in 0 1 2; do
    cod=$(http POST /api/prestamos "{\"libroId\":${LIBROS[$i]},\"socioId\":$SOCIO}")
    comprobar "prestamo $((i + 1)) de $MAXIMO -> 201" 201 "$cod"
    PRESTAMOS+=("$(jq -r .id "$TMP")")
    if [ "$i" = 0 ]; then F1=$(jq -r .fechaPrestamo "$TMP"); F2=$(jq -r .fechaLimite "$TMP"); fi
done
cod=$(http POST /api/prestamos "{\"libroId\":${LIBROS[3]},\"socioId\":$SOCIO}")
comprobar "prestamo $((MAXIMO + 1)) (supera el maximo) -> 409" 409 "$cod"

echo "== 2. Dias de prestamo de la variante ($DIAS) =="
comprobar "fechaLimite = fechaPrestamo + $DIAS dias" "$(date -d "$F1 + $DIAS days" +%F)" "$F2"

echo "== 3. Informe /api/informes/mas-prestados (publico: se prueba SIN token) =="
cod=$(http_publico GET /api/informes/mas-prestados)
comprobar "sin parametro y sin token -> 200" 200 "$cod"
comprobar "por defecto devuelve como mucho 5 filas" true "$(jq 'length <= 5' "$TMP")"
comprobar "ordenado de mayor a menor numero de prestamos" true \
    "$(jq '[.[].prestamos] == ([.[].prestamos] | sort | reverse)' "$TMP")"
cod=$(http_publico GET "/api/informes/mas-prestados?limite=2")
comprobar "limite=2 -> 200" 200 "$cod"
comprobar "limite=2 devuelve como mucho 2 filas" true "$(jq 'length <= 2' "$TMP")"
comprobar "limite=0 (fuera de rango) -> 400" 400 "$(http_publico GET "/api/informes/mas-prestados?limite=0")"
comprobar "limite=21 (fuera de rango) -> 400" 400 "$(http_publico GET "/api/informes/mas-prestados?limite=21")"
comprobar "limite=abc (no numerico) -> 400" 400 "$(http_publico GET "/api/informes/mas-prestados?limite=abc")"

echo "== 4. Cabecera X-Alumno =="
http_publico GET /api/estado > /dev/null
comprobar "X-Alumno en una respuesta correcta" "$ALUMNO" "$(cabecera_alumno)"
http GET /api/libros/999999 > /dev/null
comprobar "X-Alumno tambien en una respuesta de error (404)" "$ALUMNO" "$(cabecera_alumno)"
http_publico GET /api/socios > /dev/null
comprobar "X-Alumno tambien en un 401 (filtro antes que la seguridad)" "$ALUMNO" "$(cabecera_alumno)"

echo "== 5. aJWT, variante 1 · (a) duracion del token: $MINUTOS minutos =="
cod=$(http_publico POST /api/auth/login "{\"email\":\"$BIB_EMAIL\",\"password\":\"$BIB_PASSWORD\"}")
comprobar "login -> 200" 200 "$cod"
comprobar "expiraEnSegundos = $((MINUTOS * 60))" "$((MINUTOS * 60))" "$(jq -r .expiraEnSegundos "$TMP")"
T=$(jq -r .token "$TMP")
CARGA=$(carga_token "$T")
comprobar "claim exp - iat = $((MINUTOS * 60)) s" "$((MINUTOS * 60))" "$(echo "$CARGA" | jq '.exp - .iat')"
comprobar "claim iss = biblioteca-$ALUMNO" "biblioteca-$ALUMNO" "$(echo "$CARGA" | jq -r .iss)"

echo "== 6. aJWT, variante 1 · (b) politica de contrasenas: 8 caracteres y algun digito =="
http POST /api/socios "{\"nombre\":\"Socio politica $SUF\",\"email\":\"politica$SUF@example.com\"}" > /dev/null
http_registro() { http_publico POST /api/auth/registro "{\"email\":\"politica$SUF@example.com\",\"password\":\"$1\"}"; }
comprobar "7 caracteres con digito (abcdef1) -> 400" 400 "$(http_registro abcdef1)"
comprobar "8 caracteres sin digito (abcdefgh) -> 400" 400 "$(http_registro abcdefgh)"
comprobar "8 caracteres con digito (abcdefg1) -> 201" 201 "$(http_registro abcdefg1)"
comprobar "el hash no se devuelve en la respuesta" false "$(jq 'has("passwordHash") or has("password_hash") or has("password")' "$TMP")"

echo "== 7. aJWT, variante 1 · (c) informe mas-prestados publico =="
comprobar "sin token -> 200" 200 "$(http_publico GET /api/informes/mas-prestados)"
TOKEN="$TOKEN_BIB"

echo "== Limpieza: se devuelven los prestamos de prueba =="
for id in "${PRESTAMOS[@]}"; do
    comprobar "devolucion del prestamo $id -> 200" 200 "$(http PUT "/api/prestamos/$id/devolucion")"
done

echo
echo "Resultado: $OK correctas, $FALLO fallidas"
[ "$FALLO" -eq 0 ]
