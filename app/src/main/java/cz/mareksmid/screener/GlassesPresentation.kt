package cz.mareksmid.glassy

import android.content.Context
import android.view.Display
import android.app.Presentation
import android.os.Bundle


class GlassesPresentation(context: Context, display: Display) : Presentation(context, display) {

    lateinit var view: LoremView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        view = LoremView(context)
        setContentView(view)
    }

    fun setOffset(offset: Int) {
        view.setOffset(offset)
    }



}
