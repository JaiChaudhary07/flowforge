# FlowForge Load Tests

Uses [k6](https://k6.io/) to submit concurrent priority jobs against FlowForge.

## Run
Make sure Docker (`mysql`, `redis`) and the Spring Boot backend (`http://localhost:8080`) are running first:

```powershell
k6 run load-tests/submit-jobs.js
```

Override defaults with environment variables:
```powershell
k6 run -e BASE_URL=http://localhost:8080 -e EMAIL=you@example.com -e PASSWORD=secret load-tests/submit-jobs.js
```
