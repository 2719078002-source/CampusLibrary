# GitHub Submission — Campus Library Borrowing System

Student: Zhangxuanming (stu0253027)

## Project files

- `pom.xml` — Java 17 and Maven build configuration.
- `campus_library.sql` — database schema and demonstration data.
- `src/main/java/campus/library/` — application source code.
- `src/main/resources/assets/` — browser interface and client-side resources.

## Running the application

With the application and its MySQL-compatible database running, open `http://localhost:3000/login` in a browser.

Demonstration accounts for local assessment:

- Student: `student` / `Library123!`
- Administrator: `admin` / `Admin123!`

The supplied verification evidence records 21 browser tests passed and 0 failed. See `evidence/test-results.json` and `evidence/screenshots/`.

## Difference between commit and push

`commit` 是将更改作为一次快照保存到本地 Git 仓库，`push` 是将本地提交上传到 GitHub 等远程仓库。
