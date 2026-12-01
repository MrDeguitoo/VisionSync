# Contrato de la API · VisionSync (EFT)

Base URL: `http://<IP-LAN>:8080/api` · Swagger: `http://<IP-LAN>:8080/swagger-ui.html`
Autenticación: header `Authorization: Bearer <token>` (salvo rutas públicas).
Roles: `TECNOLOGO`, `MEDICO`, `PACIENTE`, `ADMINISTRADOR`.
Errores: `400` validación, `401` sin token/inválido, `403` sin permiso, `404` no existe. Cuerpo: `{"status":403,"mensaje":"..."}`.

> Estado: **vigente** = ya funciona hoy · **nuevo** = se implementa en la EFT.

## Autenticación (públicas)

| Ruta | Estado | Request | Response |
|---|---|---|---|
| `POST /auth/login` | vigente | `{"email":"medico@visionsync.test","password":"demo1234"}` | `{"token":"...","rol":"MEDICO","nombre":"Dr. Médico Oftalmólogo Demo","pacienteId":null}` |
| `POST /auth/registro` | nuevo | `{"nombre":"Ana Pérez","email":"ana@mail.cl","rut":"12345678-5","password":"clave1234"}` | `201` igual que login (rol `PACIENTE`) |
| `POST /auth/recuperar` | nuevo | `{"email":"ana@mail.cl"}` | `{"codigo":"482913"}` (MVP: se devuelve, sin correo) |
| `POST /auth/restablecer` | nuevo | `{"email":"ana@mail.cl","codigo":"482913","nuevaPassword":"otraClave123"}` | `204` |

## Usuarios

| Ruta | Rol | Estado | Request / Response |
|---|---|---|---|
| `GET /usuarios/me` | autenticado | nuevo | `{"id":1,"nombre":"Ana Pérez","email":"ana@mail.cl","rol":"PACIENTE","pacienteId":4}` |
| `PUT /usuarios/me` | autenticado | nuevo | `{"nombre":"Ana P.","email":"ana@mail.cl"}` → usuario actualizado |
| `PUT /usuarios/me/password` | autenticado | nuevo | `{"actual":"clave1234","nueva":"otraClave123"}` → `204` |
| `GET /usuarios` | ADMINISTRADOR | nuevo | lista de usuarios (nunca incluye contraseña) |
| `POST /usuarios` | ADMINISTRADOR | nuevo | `{"nombre":"..","email":"..","password":"..","rol":"MEDICO"}` → `201` |
| `PUT /usuarios/{id}` | ADMINISTRADOR | nuevo | `{"nombre":"..","email":"..","rol":"TECNOLOGO"}` |
| `DELETE /usuarios/{id}` | ADMINISTRADOR | nuevo | `204` |

## Tipos de informe

| Ruta | Rol | Estado | Request / Response |
|---|---|---|---|
| `GET /tipos-informe` | todos | nuevo | `[{"id":1,"nombre":"Agudeza visual","descripcion":"..."}]` |
| `POST /tipos-informe` | ADMINISTRADOR | nuevo | `{"nombre":"..","descripcion":".."}` → `201` |
| `PUT /tipos-informe/{id}` | ADMINISTRADOR | nuevo | igual que POST |
| `DELETE /tipos-informe/{id}` | ADMINISTRADOR | nuevo | `204` |

Tipos semilla: Agudeza visual, Tonometría, Campimetría, Topografía corneal, Retinografía, Informe clínico general.

## Exámenes

| Ruta | Rol | Estado | Nota |
|---|---|---|---|
| `GET /examenes?texto=&tipo=&estado=` | TECNOLOGO, MEDICO, PACIENTE (solo los suyos) | vigente | lista |
| `GET /examenes?actualizadoDesde=2026-12-01T10:00:00` | igual | nuevo | para detectar resultados nuevos (notificación local) |
| `GET /examenes/{id}` | igual | vigente | detalle |
| `POST /examenes` | TECNOLOGO | vigente | crea (estado `PENDIENTE`) |
| `PUT /examenes/{id}` | según rol | vigente | actualiza / cambia estado |
| `DELETE /examenes/{id}` | según rol | vigente | elimina |
| `GET /pacientes/{id}/historial` | PACIENTE (solo el suyo), MEDICO, TECNOLOGO, ADMINISTRADOR | nuevo | exámenes ordenados por fecha desc |

Objeto `Examen` (campos nuevos marcados):
```json
{
  "id": 1,
  "pacienteId": 1,
  "pacienteNombre": "Paciente Ficticio Uno",
  "pacienteRut": "11111111-1",
  "tipo": "Campimetría Computarizada",
  "tipoInforme": { "id": 3, "nombre": "Campimetría" },
  "ojo": "OD",
  "profesional": "Dra. Ficticia",
  "sucursal": "Sucursal Centro",
  "fechaHora": "2026-11-25T22:15:34",
  "estado": "AUTORIZADO",
  "observaciones": "Campo visual dentro de límites normales.",
  "datosInforme": "{\"od\":\"20/20\",\"oi\":\"20/25\"}",
  "resultadoResumen": "Visión normal en ambos ojos.",
  "documentoId": 1,
  "actualizadoEn": "2026-11-30T22:15:34",
  "actualizadoPor": "medico@visionsync.test"
}
```
(`tipoInforme`, `datosInforme`, `resultadoResumen` y `actualizadoPor` son nuevos.)

Estados: `PENDIENTE → REVISADO → AUTORIZADO`.

## Documentos
Se mantienen las rutas vigentes de subida y descarga asociadas a un examen. Cada documento incluye `descripcionAccesible` para TalkBack.

## Usuarios de prueba (todos con contraseña `demo1234`)
`tecnologo@visionsync.test`, `medico@visionsync.test`, `paciente@visionsync.test`, `admin@visionsync.test` (este último se agrega en la Fase A).
