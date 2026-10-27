package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.app.AlertDialog
import android.widget.EditText
import android.view.ViewGroup
import java.util.UUID

data class Atom(val id: String, var x: Float, var y: Float, var symbol: String = "C")
data class Bond(val atom1: Atom, val atom2: Atom, var order: Int = 1)

class ChemicalCanvasView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onStructureChanged: ((String) -> Unit)? = null
    var onSmilesGenerated: ((String) -> Unit)? = null
    var isEraserMode: Boolean = false

    val atoms = mutableListOf<Atom>()
    val bonds = mutableListOf<Bond>()

    private val standardValences = mapOf(
        "C" to 4,
        "O" to 2,
        "N" to 3,
        "S" to 2,
        "Cl" to 1,
        "F" to 1,
        "Br" to 1,
        "I" to 1,
        "P" to 3
    )

    fun getChemicalFormula(): String {
        val elementCounts = mutableMapOf<String, Int>()
        var totalImplicitH = 0

        for (atom in atoms) {
            // Count explicit element
            elementCounts[atom.symbol] = elementCounts.getOrDefault(atom.symbol, 0) + 1

            // Count connected bonds for this atom
            val connectedBonds = bonds.filter { it.atom1 == atom || it.atom2 == atom }
            val bondCount = connectedBonds.sumOf { it.order }

            val valence = standardValences[atom.symbol] ?: 0
            val implicitH = Math.max(0, valence - bondCount)
            totalImplicitH += implicitH
        }

        if (totalImplicitH > 0) {
            elementCounts["H"] = elementCounts.getOrDefault("H", 0) + totalImplicitH
        }

        // Format to string using Hill system (C, H, then alphabetical)
        val sb = java.lang.StringBuilder()
        if (elementCounts.containsKey("C")) {
            val count = elementCounts["C"]!!
            sb.append("C")
            if (count > 1) sb.append(count)
            elementCounts.remove("C")

            if (elementCounts.containsKey("H")) {
                val hCount = elementCounts["H"]!!
                sb.append("H")
                if (hCount > 1) sb.append(hCount)
                elementCounts.remove("H")
            }
        }

        val sortedKeys = elementCounts.keys.sorted()
        for (key in sortedKeys) {
            val count = elementCounts[key]!!
            sb.append(key)
            if (count > 1) sb.append(count)
        }

        return sb.toString()
    }

    fun getSmilesString(): String {
        if (atoms.isEmpty()) return ""

        // 1. Identify spanning tree and back-edges (ring closures)
        val spanningTreeEdges = mutableSetOf<Bond>()
        val backEdges = mutableSetOf<Bond>()
        val visitedForTree = mutableSetOf<Atom>()

        fun buildSpanningTree(curr: Atom, parent: Atom?) {
            visitedForTree.add(curr)
            val neighbors = bonds.filter { it.atom1 == curr || it.atom2 == curr }
            for (bond in neighbors) {
                val neighbor = if (bond.atom1 == curr) bond.atom2 else bond.atom1
                if (neighbor == parent) continue
                
                if (visitedForTree.contains(neighbor)) {
                    if (!spanningTreeEdges.contains(bond) && !backEdges.contains(bond)) {
                        backEdges.add(bond)
                    }
                } else {
                    spanningTreeEdges.add(bond)
                    buildSpanningTree(neighbor, curr)
                }
            }
        }

        for (atom in atoms) {
            if (!visitedForTree.contains(atom)) {
                buildSpanningTree(atom, null)
            }
        }

        // 2. Assign ring numbers to back-edges
        val bondToRingNumber = mutableMapOf<Bond, Int>()
        backEdges.forEachIndexed { index, bond -> 
            bondToRingNumber[bond] = index + 1
        }
        
        val atomRingNumbers = mutableMapOf<Atom, MutableList<Pair<Bond, Int>>>()
        for ((bond, ringNum) in bondToRingNumber) {
            atomRingNumbers.getOrPut(bond.atom1) { mutableListOf() }.add(bond to ringNum)
            atomRingNumbers.getOrPut(bond.atom2) { mutableListOf() }.add(bond to ringNum)
        }

        // 3. Generate SMILES string via DFS on spanning tree
        val visitedPrint = mutableSetOf<Atom>()
        val printedRingBonds = mutableSetOf<Bond>()
        val sb = java.lang.StringBuilder()

        fun dfsPrint(curr: Atom, fromBond: Bond?) {
            visitedPrint.add(curr)

            if (fromBond != null) {
                when (fromBond.order) {
                    2 -> sb.append("=")
                    3 -> sb.append("#")
                }
            }

            sb.append(curr.symbol)

            // Append ring closures
            atomRingNumbers[curr]?.forEach { (bond, ringNum) ->
                val ringStr = if (ringNum >= 10) "%$ringNum" else ringNum.toString()
                if (!printedRingBonds.contains(bond)) {
                    when (bond.order) {
                        2 -> sb.append("=")
                        3 -> sb.append("#")
                    }
                    printedRingBonds.add(bond)
                }
                sb.append(ringStr)
            }

            val childrenBonds = spanningTreeEdges
                .filter { it.atom1 == curr || it.atom2 == curr }
                .filter { it != fromBond }
                .filter { 
                    val neighbor = if (it.atom1 == curr) it.atom2 else it.atom1
                    !visitedPrint.contains(neighbor) 
                }

            for (i in childrenBonds.indices) {
                val bond = childrenBonds[i]
                val nextAtom = if (bond.atom1 == curr) bond.atom2 else bond.atom1
                val isBranch = i < childrenBonds.size - 1
                
                if (isBranch) sb.append("(")
                dfsPrint(nextAtom, bond)
                if (isBranch) sb.append(")")
            }
        }

        for (atom in atoms) {
            if (!visitedPrint.contains(atom)) {
                if (sb.isNotEmpty()) sb.append(".")
                dfsPrint(atom, null)
            }
        }

        return sb.toString()
    }

    private fun notifyStructureChanged() {
        onStructureChanged?.invoke(getChemicalFormula())
        onSmilesGenerated?.invoke(getSmilesString())
    }

    private val bondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        strokeWidth = 5f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 50f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val tempBondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        strokeWidth = 5f
        style = Paint.Style.STROKE
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    private val touchThreshold = 60f
    
    private var activeAtom: Atom? = null
    private var activeBond: Bond? = null
    private var tempEndX: Float = 0f
    private var tempEndY: Float = 0f
    private var isDragging = false
    private var downX = 0f
    private var downY = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Draw real bonds
        for (bond in bonds) {
            val dx = bond.atom2.x - bond.atom1.x
            val dy = bond.atom2.y - bond.atom1.y
            val length = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (length == 0f) continue
            
            val nx = -dy / length
            val ny = dx / length
            val offset = 12f // distance between parallel lines
            
            when (bond.order) {
                1 -> {
                    canvas.drawLine(bond.atom1.x, bond.atom1.y, bond.atom2.x, bond.atom2.y, bondPaint)
                }
                2 -> {
                    val ox = nx * (offset / 2)
                    val oy = ny * (offset / 2)
                    canvas.drawLine(bond.atom1.x + ox, bond.atom1.y + oy, bond.atom2.x + ox, bond.atom2.y + oy, bondPaint)
                    canvas.drawLine(bond.atom1.x - ox, bond.atom1.y - oy, bond.atom2.x - ox, bond.atom2.y - oy, bondPaint)
                }
                3 -> {
                    val ox = nx * offset
                    val oy = ny * offset
                    canvas.drawLine(bond.atom1.x, bond.atom1.y, bond.atom2.x, bond.atom2.y, bondPaint)
                    canvas.drawLine(bond.atom1.x + ox, bond.atom1.y + oy, bond.atom2.x + ox, bond.atom2.y + oy, bondPaint)
                    canvas.drawLine(bond.atom1.x - ox, bond.atom1.y - oy, bond.atom2.x - ox, bond.atom2.y - oy, bondPaint)
                }
                else -> {
                    canvas.drawLine(bond.atom1.x, bond.atom1.y, bond.atom2.x, bond.atom2.y, bondPaint)
                }
            }
        }

        // Draw temporary bond
        if (activeAtom != null && isDragging) {
            canvas.drawLine(activeAtom!!.x, activeAtom!!.y, tempEndX, tempEndY, tempBondPaint)
        }

        // Draw atoms
        for (atom in atoms) {
            if (atom.symbol != "C") {
                val textHeight = textPaint.descent() - textPaint.ascent()
                val textOffset = (textHeight / 2) - textPaint.descent()
                canvas.drawCircle(atom.x, atom.y, 35f, bgPaint)
                canvas.drawText(atom.symbol, atom.x, atom.y + textOffset, textPaint)
            }
        }
    }

    private fun findAtomAt(x: Float, y: Float): Atom? {
        return atoms.find { Math.hypot((it.x - x).toDouble(), (it.y - y).toDouble()) < touchThreshold }
    }

    private fun getBondAtCoordinate(x: Float, y: Float, threshold: Float): Bond? {
        for (bond in bonds) {
            val x1 = bond.atom1.x
            val y1 = bond.atom1.y
            val x2 = bond.atom2.x
            val y2 = bond.atom2.y
            
            val l2 = Math.pow((x2 - x1).toDouble(), 2.0) + Math.pow((y2 - y1).toDouble(), 2.0)
            if (l2 == 0.0) continue
            
            var t = ((x - x1) * (x2 - x1) + (y - y1) * (y2 - y1)) / l2
            t = Math.max(0.0, Math.min(1.0, t))
            
            val projX = x1 + t * (x2 - x1)
            val projY = y1 + t * (y2 - y1)
            
            val distance = Math.hypot((projX - x).toDouble(), (projY - y).toDouble())
            if (distance < threshold) {
                return bond
            }
        }
        return null
    }

    private fun pruneOrphans() {
        val connectedAtoms = bonds.flatMap { listOf(it.atom1, it.atom2) }.toSet()
        atoms.removeAll { it.symbol == "C" && !connectedAtoms.contains(it) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        if (isEraserMode) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                val clickedAtom = findAtomAt(x, y)
                if (clickedAtom != null) {
                    atoms.remove(clickedAtom)
                    bonds.removeAll { it.atom1 == clickedAtom || it.atom2 == clickedAtom }
                    pruneOrphans()
                    invalidate()
                    notifyStructureChanged()
                } else {
                    val clickedBond = getBondAtCoordinate(x, y, 40f)
                    if (clickedBond != null) {
                        bonds.remove(clickedBond)
                        pruneOrphans()
                        invalidate()
                        notifyStructureChanged()
                    }
                }
            }
            return true
        }

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = x
                downY = y
                isDragging = false
                
                val clickedAtom = findAtomAt(x, y)
                val clickedBond = getBondAtCoordinate(x, y, 40f)
                
                if (clickedAtom != null) {
                    activeAtom = clickedAtom
                } else if (clickedBond != null) {
                    activeBond = clickedBond
                } else {
                    val newAtom = Atom(UUID.randomUUID().toString(), x, y)
                    atoms.add(newAtom)
                    activeAtom = newAtom
                    invalidate()
                    notifyStructureChanged()
                }
                tempEndX = x
                tempEndY = y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (Math.hypot((x - downX).toDouble(), (y - downY).toDouble()) > 10f) {
                    isDragging = true
                }
                if (activeAtom != null && isDragging) {
                    tempEndX = x
                    tempEndY = y
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val upAtom = findAtomAt(x, y)
                if (!isDragging) {
                    if (activeAtom != null && upAtom == activeAtom) {
                        // Single tap on atom
                        showChangeSymbolDialog(activeAtom!!)
                    } else if (activeBond != null) {
                        // Single tap on bond
                        activeBond!!.order = (activeBond!!.order % 3) + 1
                        invalidate()
                        notifyStructureChanged()
                    }
                } else if (isDragging && activeAtom != null) {
                    var changed = false
                    val targetAtom = upAtom ?: Atom(UUID.randomUUID().toString(), x, y).also { 
                        atoms.add(it)
                        changed = true
                    }
                    if (activeAtom != targetAtom) {
                        // Avoid duplicates
                        val existing = bonds.find { 
                            (it.atom1 == activeAtom && it.atom2 == targetAtom) || 
                            (it.atom1 == targetAtom && it.atom2 == activeAtom) 
                        }
                        if (existing == null) {
                            bonds.add(Bond(activeAtom!!, targetAtom))
                            changed = true
                        }
                    }
                    if (changed) notifyStructureChanged()
                }
                activeAtom = null
                activeBond = null
                isDragging = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun showChangeSymbolDialog(atom: Atom) {
        val editText = EditText(context).apply {
            setText(atom.symbol)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        AlertDialog.Builder(context)
            .setTitle("Change Element")
            .setView(editText)
            .setPositiveButton("OK") { _, _ ->
                val newSymbol = editText.text.toString().trim()
                if (newSymbol.isNotEmpty() && newSymbol != atom.symbol) {
                    atom.symbol = newSymbol
                    invalidate()
                    notifyStructureChanged()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
