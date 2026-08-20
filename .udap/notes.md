# Project Notes — springboot-eks7api

## Blueprint
- Template: spring-boot-eks@1.0.5 (official)
- Module choices: build_tool=maven, database=postgres
- Params: kubernetes_version=1.33, node_instance_type=t3.medium, node_desired_size=2,
  db_instance_class=db.t4g.micro, app_replicas=2

## Architecture decisions
- EKS 1.33 (Standard support) in us-east-1, t3.medium x2 nodes
- RDS PostgreSQL 16, db.t4g.micro, single-AZ, encrypted gp3, 7-day backups
- No NAT gateway (cost); pods run on public subnets (EKS nodes, not pods, get public IPs)
- KMS envelope encryption for K8s Secrets
- Flyway runs as K8s Job BEFORE new Deployment is applied (configure stage)
- /health = liveness (no DB touch); /ready = readiness (DB ping when configured)
- H2 in PostgreSQL-compat mode for unit tests — Flyway disabled in test profile

## Fresh pieces generated
- src/main/java/com/example/app/web/ItemsController.java — CRUD for `items` table
- src/test/java/com/example/app/ItemsControllerTest.java — 7 test cases
- src/test/resources/application-test.yaml — test profile (H2, no Flyway)
- src/test/resources/schema-test.sql — H2-compat DDL for test fixtures
- pom.xml — added H2 test dependency (h2 scope=test)
- infra/versions.tf — fixed Blueprint tag (was "nodejs-eks", now "spring-boot-eks")

## Known pitfalls recorded
- aws provider pinned to ~> 5.82.0: from 5.83.0 aws_db_instance.password is write-only,
  breaking terraform output -raw database_password in configure stage
- RDS CA bundle: rds-global-bundle.pem baked into image; pgjdbc needs sslrootcert= path,
  not JVM truststore (unlike MySQL/MariaDB/Oracle drivers)
- No cache_valid_time on apt refreshes per known pitfall #1c
- Checkstyle: line length 120, NeedBraces, UnusedImports — all imports verified

## Status
- Design: approved
- Plan: approved
- Generation: complete
- validate_project: pending
- test_project: pending
