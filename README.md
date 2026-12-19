# boveda-ms-pedidos

Microservicio de pedidos de Bóveda Mítica. Puerto 8083, esquema Oracle `BOVEDA_PEDIDOS`.

## Requisitos

- Java 21 y Maven 3.9.
- Oracle Autonomous Database con el Wallet descomprimido (por defecto en `C:/Wallet_dbfullstack3`).

## Variables de entorno

| Variable | Uso |
| --- | --- |
| `PUERTO` | Puerto HTTP (por defecto 8083) |
| `DB_URL` | URL JDBC con `TNS_ADMIN` apuntando al Wallet |
| `DB_USUARIO` | Usuario del esquema (por defecto `BOVEDA_PEDIDOS`) |
| `DB_CLAVE` | Clave del esquema |
| `JWT_SECRETO` | Secreto HS256 compartido con ms-usuarios |

## Ejecución

```bash
mvn spring-boot:run
```

Documentación de la API: `http://localhost:8083/swagger-ui.html`.

## Pruebas y cobertura

```bash
mvn verify
```

El reporte de JaCoCo queda en `target/site/jacoco/index.html` y el build falla bajo 80% de líneas cubiertas. Para enviarlo a SonarQube:

```bash
mvn verify sonar:sonar -Dsonar.token=TU_TOKEN
```

## Base de datos

Los scripts de `db/` crean las tablas y los datos iniciales. Se ejecutan conectado como `BOVEDA_PEDIDOS`.
