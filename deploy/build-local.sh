#!/usr/bin/env bash
# 本地打包：后端 jar + 前端 dist，产物集中到 deploy/out/ 便于上传服务器
#
# 用法（项目根目录执行）：bash deploy/build-local.sh
# 平台无关：阿里云 / 腾讯云 / AWS 均可，服务器只需 JDK 17 + MySQL 8 + Nginx。
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/deploy/out"

# 本机工具链未加入 PATH，用绝对路径（见 README「本地环境」）
JAVA_HOME="${JAVA_HOME:-$HOME/.workbuddy/binaries/jdk17/jdk-17.0.21+9}"
MVN="${MVN:-$HOME/.workbuddy/binaries/maven/apache-maven-3.9.16/bin/mvn}"
MVN_SETTINGS="${MVN_SETTINGS:-$HOME/.workbuddy/binaries/maven/settings-aliyun.xml}"

echo "==> 1/4 清理旧产物"
rm -rf "$OUT"
mkdir -p "$OUT"

echo "==> 2/4 构建后端（跳过测试，测试在 S5 集中跑）"
cd "$ROOT/backend"
JAVA_HOME="$JAVA_HOME" "$MVN" -B -q -s "$MVN_SETTINGS" clean package -DskipTests
cp target/shop-backend-0.0.1-SNAPSHOT.jar "$OUT/shop-backend.jar"

echo "==> 3/4 构建前端（生产构建，API 走同域 /api）"
cd "$ROOT/frontend"
# 生产环境不设 VITE_API_BASE_URL，http.ts 会回退到相对路径 /api
npm run build

echo "==> 4/4 打包前端静态资源"
tar -czf "$OUT/frontend-dist.tar.gz" -C "$ROOT/frontend" dist

cat <<'EOF'

打包完成，产物：
  deploy/out/shop-backend.jar
  deploy/out/frontend-dist.tar.gz

上传（把 USER@HOST 换成你的服务器）：
  scp deploy/out/shop-backend.jar      USER@HOST:/opt/shop/
  scp deploy/out/frontend-dist.tar.gz  USER@HOST:/opt/shop/
EOF
