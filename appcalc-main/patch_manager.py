with open('app/src/main/java/com/example/data/sds/local/SdsDownloadManager.kt', 'r') as f:
    content = f.read()

content = content.replace('import com.squareup.moshi.Moshi', 'import com.squareup.moshi.Moshi\nimport com.squareup.moshi.Types')
content = content.replace('moshi.adapter<List<String>>(List::class.java)', 'moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))')

with open('app/src/main/java/com/example/data/sds/local/SdsDownloadManager.kt', 'w') as f:
    f.write(content)
