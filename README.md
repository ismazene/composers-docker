# My Favourite Composer v2.5 en Docker

Aplicacion Spring Boot de Desarrollo Web en Entorno Servidor (unidad 4) preparada para desplegar con Docker.

- `Dockerfile`: multi-stage, compila con Maven y ejecuta el jar con el JRE (es el que usan Render, Railway y SnapDeploy).
- `Dockerfile.local`: version del tutorial, copia el jar ya generado con `./mvnw clean package`.

```bash
docker build -t appspring .
docker run -p 8080:8080 appspring
```
