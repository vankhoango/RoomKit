# Troubleshooting

[README](../README.md)

| Symptom | Action |
|---|---|
| RK1507: Count requires a Room entity | Pass `TodoEntity::class`, not `TodoDao::class`; check `androidx.room3.Entity`. |
| RK1415 | Check constant type, operator and literal; see [conditions](conditions.md). |
| Unresolved buildAppDatabase | Fix earlier KSP errors first; check both processors and import from database package. |
| Kotlin metadata 2.4 vs compiler 2.2 | Use a compatible compiler (baseline 2.4.21); check actual AGP Kotlin compiler selection. Do not suppress metadata checks. |
| Schema export warning | Configure Room schema export or deliberately disable export for disposable tests. |
| KOIN-D002 | Register ViewModel, check component scan scope and loaded modules. This is a Koin diagnostic. |

If `value` is unresolved, check the resolved runtime dependency and ensure the compiler uses the same RoomKit version.
