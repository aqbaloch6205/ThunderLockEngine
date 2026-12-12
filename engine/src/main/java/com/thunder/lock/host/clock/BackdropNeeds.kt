package com.thunder.lock.host.clock

import com.thunder.lock.domain.model.ClockFace
import com.thunder.lock.domain.model.ColumnNode
import com.thunder.lock.domain.model.FaceNode
import com.thunder.lock.domain.model.FaceTextEffect
import com.thunder.lock.domain.model.LayerNode
import com.thunder.lock.domain.model.RowNode
import com.thunder.lock.domain.model.StackNode

internal object BackdropNeeds {

    fun of(face: ClockFace): Boolean =
        (face.layers.map { it.effect } + effectsOf(face.large) + effectsOf(face.small)).any { it.usesBackdrop() }

    private fun effectsOf(node: FaceNode): List<FaceTextEffect> = when (node) {
        is LayerNode -> listOfNotNull(node.effect)
        is RowNode -> node.children.flatMap(::effectsOf)
        is ColumnNode -> node.children.flatMap(::effectsOf)
        is StackNode -> node.children.flatMap(::effectsOf)
    }

    private fun FaceTextEffect.usesBackdrop(): Boolean = this == FaceTextEffect.BLEND || this == FaceTextEffect.GLASS
}
