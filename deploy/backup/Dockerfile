# syntax=docker/dockerfile:1
# Nightly backups of both databases (backup.sh). Built on the same MongoDB image as the database,
# so mongodump/mongorestore match it. Ubuntu's postgresql-client-16 matches the PostgreSQL 16
# server; age encrypts; rclone copies off the machine; curl pings Healthchecks.io.
#   docker build -t churn-of-ages-backup deploy/backup
FROM rclone/rclone:1.76.0 AS rclone

FROM mongo:8
COPY --from=rclone /usr/local/bin/rclone /usr/local/bin/rclone
RUN apt-get update \
    && apt-get install -y --no-install-recommends postgresql-client-16 age curl ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /backups
COPY --chmod=755 backup.sh backup-loop.sh healthcheck.sh restore.sh /usr/local/bin/
HEALTHCHECK --interval=5m --timeout=10s --start-period=30s --retries=1 CMD ["healthcheck.sh"]
ENTRYPOINT ["backup-loop.sh"]
