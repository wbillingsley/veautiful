package com.wbillingsley.veautiful.doctacular

import com.wbillingsley.veautiful.html.VDomContent

class AudioLayout(site:Site) {

  def renderAudio(site:Site, name:String, audio:AudioResource):VDomContent =
    site.renderPage(audio.embeddedPlayer)

}
