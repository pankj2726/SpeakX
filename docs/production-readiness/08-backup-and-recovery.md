# 08 - Backup & Disaster Recovery

Client Drive `appDataFolder` backup (`DriveAppDataSync.kt`) hardened with strict `existingFileId` regex. `allowBackup=false` + `<device-transfer>` exclusions active. Git checkpoint: `checkpoint/pre-missions-baseline` (`5a6a0437`). Owner action: configure scheduled server DB exports (target RPO 24h, RTO 2h).
