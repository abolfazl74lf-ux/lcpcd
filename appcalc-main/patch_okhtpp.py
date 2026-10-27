with open('app/src/main/java/com/example/data/sds/remote/SdsRemoteDataSource.kt', 'r') as f:
    content = f.read()

content = content.replace('import okhttp.', 'import okhttp3.')

with open('app/src/main/java/com/example/data/sds/remote/SdsRemoteDataSource.kt', 'w') as f:
    f.write(content)
