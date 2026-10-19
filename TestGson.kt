import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

fun main() {
    val gson = Gson()
    val list: List<DoubleArray> = listOf(doubleArrayOf(1.1, 2.2), doubleArrayOf(3.3, 4.4))
    val json = gson.toJson(list)
    println("Serialized: " + json)

    val type = object : TypeToken<List<List<Double>>>() {}.type
    val listOfLists: List<List<Double>> = gson.fromJson(json, type)
    val outList = listOfLists.map { it.toDoubleArray() }
    
    println("Deserialized size: " + outList.size)
    println("Val 1: " + outList[0][0])
}
