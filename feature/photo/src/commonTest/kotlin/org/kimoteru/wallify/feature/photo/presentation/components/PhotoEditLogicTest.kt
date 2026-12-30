package org.kimoteru.wallify.feature.photo.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.kimoteru.wallify.core.model.photo.UpdatePhotoLocation
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.testing.data.photo
import org.kimoteru.wallify.feature.photo.presentation.components.PhotoEditContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.EditField

class PhotoEditLogicTest {

    private val logic = PhotoEditLogic()

    @Test
    fun changedFieldsAreGivenToSendAndTheFormStays() {
        logic.show(photo())
        logic.obtainUiEvent(UiEvent.UpdateField(EditField.Location, "Oslo"))

        val changes = logic.submit(photo())

        assertEquals(UpdatePhotoParams(location = UpdatePhotoLocation(name = "Oslo")), changes)
        assertEquals("Oslo", logic.uiState.value.form?.get(EditField.Location))
    }

    @Test
    fun formWithoutChangesClosesWithNothingToSend() {
        logic.show(photo())

        val changes = logic.submit(photo())

        assertNull(changes)
        assertNull(logic.uiState.value.form)
    }

    @Test
    fun nothingIsSentWhileTheFormIsBeingSaved() {
        logic.show(photo())
        logic.obtainUiEvent(UiEvent.UpdateField(EditField.Location, "Oslo"))
        logic.updateIsSaving(true)

        assertNull(logic.submit(photo()))
    }
}