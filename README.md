# HealthRx Webhook Challenge - Spring Boot (JAVA)


1. On startup, it calls the `generateWebhook` endpoint:
   `POST https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA`
2. It receives:
   - `webhook` URL
   - `accessToken` (JWT) to use in the `Authorization` header
3. It computes the final SQL query for **Question 1** (MySQL).
4. It sends the query to the received webhook URL with:
   - Header: `Authorization: <accessToken>`
   - Body:
     ```json
     {
       "finalQuery": "MY_SQL_QUERY_HERE"
     }
     ```

## Final SQL Query (MySQL)

```sql
WITH emp_salary AS (
    SELECT e.EMP_ID,
           e.FIRST_NAME,
           e.LAST_NAME,
           e.DOB,
           d.DEPARTMENT_NAME,
           SUM(p.AMOUNT) AS SALARY
    FROM EMPLOYEE e
    JOIN DEPARTMENT d
      ON e.DEPARTMENT = d.DEPARTMENT_ID
    JOIN PAYMENTS p
      ON p.EMP_ID = e.EMP_ID
    WHERE DAY(p.PAYMENT_TIME) <> 1
    GROUP BY e.EMP_ID, e.FIRST_NAME, e.LAST_NAME, e.DOB, d.DEPARTMENT_NAME
),
ranked AS (
    SELECT DEPARTMENT_NAME,
           SALARY,
           CONCAT(FIRST_NAME, ' ', LAST_NAME) AS EMPLOYEE_NAME,
           TIMESTAMPDIFF(YEAR, DOB, CURDATE()) AS AGE,
           ROW_NUMBER() OVER (PARTITION BY DEPARTMENT_NAME ORDER BY SALARY DESC) AS rn
    FROM emp_salary
)
SELECT DEPARTMENT_NAME,
       SALARY,
       EMPLOYEE_NAME,
       AGE
FROM ranked
WHERE rn = 1
ORDER BY DEPARTMENT_NAME;
```

