package com.nina.sse.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class SseEvent
{

    /**
     * Jedinstveni identifikator Event-a
     * Last-Event-ID koji klijent moze koristiti u headeru oznacava poslednji razmenjeni event
     * cime se omoguvava nesmetani nastavak komunikacije bez gubitaka poruka
     */
    private String id;

    /**
     * Payload poruke koja se razmenjuje putem SSE konekcije
     */
     private EventData data;

     private String comment;

    /**
     * pogodno za filtriranje razlicitih eventa, pa shodno tome i obraditi dogadjaj.
     * primer: notifikacija, alert..
     */
    private String type;
}
