# 数据库配置
```bash
docker run -d \
  --name pgvector \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=whdz#125 \
  -e POSTGRES_DB=mydb \
  -p 5444:5432 \
  -v /home/cug/cs/pgvector/data:/var/lib/postgresql/data \
  ankane/pgvector:latest
```


