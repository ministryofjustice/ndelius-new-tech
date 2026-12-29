# 'NDelius New Technology' Web Application

[![GitHub Actions pipeline](https://github.com/ministryofjustice/ndelius-new-tech/actions/workflows/pipeline.yml/badge.svg)](https://github.com/ministryofjustice/ndelius-new-tech/actions/workflows/pipeline.yml)

A [Play Framework](https://www.playframework.com/) based website.

Fully asynchronous and non-blocking from the ground up, with the potential to serve 10,000 concurrent users from a single server.

---

## Development

Prerequisites:
- Java 25
- [sbt](http://www.scala-sbt.org/release/docs) (Scala Build Tool)
- Node 24 (see `.nvmrc`)
- [nDelius Wrapper](https://github.com/ministryofjustice/ndelius-wrapper)
- [PDF Generator](https://github.com/ministryofjustice/pdf-generator)
- Docker
- Chrome
- Postman

### Chrome SameSite update

Changes to Chrome mean we must disable SameSite by default cookies in order to run the project locally.

To do this; in Chrome visit:

[chrome://flags/](chrome://flags/)

Change **SameSite by default cookies** to *Disabled*

### Elasticsearch and MongoDB

The project requires MongoDB and Eleasticsearch v6.x, the easiest way is to use Docker Compose:

```
docker-compose up
```

### PDF Generator

Clone the [PDF Generator](https://github.com/ministryofjustice/pdf-generator) repository and run:

```
./gradlew clean run
```

### Run nDelius New Tech

#### Node dependencies

Use Node 24, as specified in `.nvmrc`.

```
npm i
```

Pass the required environment variables and start the application:

```
OFFENDER_API_PROVIDER=stub ELASTIC_SEARCH_SCHEME=http STORE_PROVIDER=mongo PARAMS_USER_TOKEN_VALID_DURATION=10000d sbt -Dlogback.application.level=DEBUG run
```

### nDelius Wrapper

Clone the [nDelius Wrapper](https://github.com/ministryofjustice/ndelius-wrapper) repository.

Install dependencies

```
npm i
``` 

Start the nDelius Wrapper

```
ELASTIC_SEARCH_URL=http://127.0.0.1:9200 NEW_TECH_BASE_URL=http://127.0.0.1:9000/ npm start
```

You can now use nDelius New Tech at:

http://127.0.0.1:3000 

---

## Building and running

Prerequisites:
- sbt (Scala Build Tool) http://www.scala-sbt.org/release/docs
- Chrome

Build command (includes running unit and integration tests):
- `sbt assembly`

Environment variables

`
PARAMS_USER_TOKEN_VALID_DURATION=2000d \
STORE_PROVIDER=mongo \
OFFENDER_API_PROVIDER=stub \
APPLICATION_SECRET=mySuperSecretKeyThing \
ELASTIC_SEARCH_HOST=<the hostname of your ES cluster> \
ELASTIC_SEARCH_PORT=443 \
ELASTIC_SEARCH_SCHEME=https \
NOMIS_API_BASE_URL=<the URL of the NOMIS system> \
NOMIS_PAYLOAD_TOKEN=<the NOMIS API payload token> \
NOMIS_PRIVATE_KEY=<the NOMIS API private key> \
ANALYTICS_MONGO_CONNECTION=<the URL of you MongoDb instance>/analytics \
sbt -Dlogback.application.level=DEBUG run`

Running deployable fat jar (after building):
- `APPLICATION_SECRET=abcdefghijk java -jar ndelius2.jar` (in the `target/scala-2.11` directory)

Configuration parameters can be supplied via environment variables. See `application.conf` for full list of variables. 

e.g.:
- `STORE_ALFRESCO_URL=http://alfresco/ sbt run`
- `STORE_ALFRESCO_URL=http://alfresco/ APPLICATION_SECRET=abcdefghijk java -jar ndelius2.jar`

The website endpoint defaults to local port 9000.

Run all tests:
- sbt clean test

Run frontend tests:
- npm test

### GitHub Actions build and deployment

The **Pipeline** runs Jest, sbt unit tests, both Cucumber suites, and Helm lint on branch pushes. It assembles a versioned JAR and builds a Docker image without publishing it on feature branches. Pushes to `main` publish to `ghcr.io/ministryofjustice/ndelius-new-tech` and deploy that version to `test` and `preprod`. Manual pipeline runs publish and deploy only when run on `main` with **push** enabled.

Use **Deploy to environment** to deploy or roll back to an existing GHCR image tag.

### Development notes

The [Play Framework](https://www.playframework.com/) provides the [Google Guice](https://github.com/google/guice/wiki/Motivation) Dependency 
Injection framework as standard, and [MVC](https://en.wikipedia.org/wiki/Model%E2%80%93view%E2%80%93controller) based 
Webpages are generated via Play Framework [Twirl](https://www.playframework.com/documentation/2.5.x/ScalaTemplates) templates.

### Building and running with Docker

- Build Docker Image `./buildDocker.sh`
- Run Docker Container `docker run -d -p 9000:9000 --name ndelius2 -e APPLICATION_SECRET=abcdef ndelius2`

### Dependencies
 - Alfresco
 - Delius Offender API 
 - Elastic Search
 - PDF Generator
 - MongoDb (for Analytics)
 - Custody API (NOMIS)