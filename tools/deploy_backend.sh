#!/usr/bin/env bash
# Runs on the server via deploy.sh. Arguments are supplied by the local wrapper.
set -Eeuo pipefail
backend_dir=$1
stage_dir=$2
health_url=$3
cd "$backend_dir"
set -a
. ./blog.env
set +a
command -v mysql >/dev/null
command -v mysqldump >/dev/null
: "${JWT_SECRET:?JWT_SECRET is required in blog.env}"
if [ "${#JWT_SECRET}" -lt 32 ]; then
  echo 'JWT_SECRET must contain at least 32 characters.' >&2
  exit 1
fi
export MYSQL_PWD=${DB_PASSWORD:-}
database_backup="$stage_dir/database-before-migrations.sql"
mysqldump --host="${DB_HOST:-127.0.0.1}" --port="${DB_PORT:-3306}" --user="${DB_USERNAME:?DB_USERNAME is required}" \
  --single-transaction --routines --triggers --no-tablespaces \
  "${DB_NAME:-xiaolai_blog}" > "$database_backup"
chmod 600 "$database_backup"
for migration in user_role.sql migration_gallery.sql gallery_frame.sql music.sql note.sql progress.sql migration_token_version.sql migration_features.sql migration_review_fixes.sql; do
  if ! mysql --host="${DB_HOST:-127.0.0.1}" --port="${DB_PORT:-3306}" --user="${DB_USERNAME:?DB_USERNAME is required}" \
      "${DB_NAME:-xiaolai_blog}" < "$stage_dir/$migration"; then
    echo "Migration $migration failed. Restore the pre-migration database snapshot at $database_backup before retrying." >&2
    exit 1
  fi
done
unset MYSQL_PWD

backup="$stage_dir/blog.previous.jar"
cp blog-1.0.0.jar "$backup"
rollback() {
  code=$?
  trap - ERR
  echo 'Backend deployment failed; restoring previous jar.' >&2
  cp "$backup" blog-1.0.0.jar.rollback
  chown www:www blog-1.0.0.jar.rollback
  mv -f blog-1.0.0.jar.rollback blog-1.0.0.jar
  systemctl restart blog || true
  exit "$code"
}
trap rollback ERR
cp "$stage_dir/blog-1.0.0.jar" blog-1.0.0.jar.new
chown www:www blog-1.0.0.jar.new
chmod 644 blog-1.0.0.jar.new
mv -f blog-1.0.0.jar.new blog-1.0.0.jar
systemctl restart blog

healthy=false
for attempt in 1 2 3 4 5 6; do
  if systemctl is-active --quiet blog \
      && health_payload="$(curl --fail --silent --show-error --max-time 5 "$health_url")" \
      && [[ "$health_payload" == *"<rss"* ]]; then
    healthy=true
    break
  fi
  sleep 5
done
if [ "$healthy" != true ]; then
  echo "Remote health check failed: $health_url. Database migrations remain applied; restore $database_backup before reverting the schema." >&2
  false
fi
trap - ERR
echo 'Backend deployed and remote health check passed.'
