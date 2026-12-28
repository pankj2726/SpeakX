# 04 - Authorization Matrix

| Resource | Anonymous | Owner | Other User | Service Role |
| --- | --- | --- | --- | --- |
| `users/{uid}` | DENY | RW (5-field) | DENY | ALLOW |
| `users` list | DENY | DENY | DENY | ALLOW |
| `speakx-voice` | DENY | Quota | Own quota | N/A |
| `increment_question_history` | DENY | Backend | Backend | EXECUTE |
