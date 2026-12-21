# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Backend of Yummy POS, a restaurant point-of-sale system that runs offline on one Windows PC. Spring Boot 4.2, Java 17, Maven, MySQL. The frontend is a separate repository, `yummy_pos`.

The full design is in `../docs/spec.md` and `../docs/architecture.md` (outside this repository). Read the relevant sections before building a feature. Check `pom.xml` before using a library, because some planned ones are not added yet.

## Commands

In PowerShell use `.\mvnw.cmd` instead of `./mvnw`.

```bash
./mvnw spring-boot:run                          # http://localhost:8080
./mvnw clean package                            # builds an executable WAR
./mvnw test
./mvnw test -Dtest=ClassName                    # one class
./mvnw test -Dtest=ClassName#methodName         # one method
```

To run the app, copy `local.properties.example` to `local.properties` (not committed) and fill it in. Tests need a running MySQL and use a separate `yummy_pos_test` database, with the same login unless `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` are set. Docker is not installed on this PC, so Testcontainers is not used.

## Git workflow

- Never commit directly to `main` or `development`.
- Start each feature from an up-to-date `development`, on a branch named `feat/feature_name`, e.g. `feat/order_discount`. Use `fix/name` for bug fixes.
- If a feature needs both repositories, use the same branch name in each.
- Make small commits, each with one purpose and in a working state. Do not put a whole feature in one commit.
- Commit message format: `type(scope): short description`, e.g. `feat(orders): add discount endpoint`. Types: `feat`, `fix`, `refactor`, `style`, `test`, `docs`, `chore`.
- Run `./mvnw test` before committing.
- Merge finished features into `development`. `main` receives only tested releases from `development`.
- Do not rewrite history that has been pushed.
- A push to `development` runs the checks on GitHub, and a push to `main` also updates the public demo (`.github/workflows/ci-cd.yml`, see `deploy/server/CI-CD.md`).

## Architecture

Controller → service interface → `service.impl` → repository. Controllers accept and return DTOs, never entities. Business rules belong in services. The base package is `com.riskhan.yummy_pos._bk` (the underscore is intentional; keep it).

- **Money:** use `BigDecimal`, rounded half up, never `double`. Only `OrderCalculator` computes bill totals.
- **Stock:** deducted when a line is *sent to the kitchen*, not at payment; paying sends any remaining `NEW` lines first. Only `StockService` changes quantities, and every change writes a `stock_movement`.
- **History:** name, price, recipe quantities and ingredient cost are copied onto the order when it is made, so later menu changes never alter old bills or profit. Used records are deactivated, not deleted.
- **Locking:** lock the order row first, then ingredient rows in ID order.
- **Business day:** starts at the hour in the settings (4 AM by default), so use `BusinessTime.businessDate` and `startOf` for order dates and reports, never the calendar date.
- **Order services:** load and return orders through `OrderAccess`; only `KitchenService` sends or voids lines.
- **Reports:** SQL is in `ReportRepository`, and columns and totals are in `ReportServiceImpl`. Sales count on the paid date and refunds on the refund date, so past days never change.
- **Approval:** only `ApprovalService` checks it. A manager approves by sending credentials with the cashier's request. Wrong approver credentials return 403, not 401, because a 401 makes the frontend refresh the cashier's token.
- **Failed logins:** attempts are counted in a separate transaction, so a rollback does not lose them.
- **Menu photos:** files live in `app.images.dir` (`./data/menu-images`, not committed); the table stores only the file name. `GET /api/menu-images/{file}` is public, because an `img` tag cannot send a token.
- **CORS:** configured once in Spring Security; no `@CrossOrigin`.
- **Production:** `deploy/install.ps1` installs or updates the live app in `C:\YummyPOS` (port 8090, database `yummy_pos`). The backend then serves the React app through `WebAppConfig`. Test changes to these scripts with a practice installation, see `deploy/README.md`.
- **Schema:** changes go through Flyway migrations only. Never edit a migration that has been pushed. The order table is named `orders`.
