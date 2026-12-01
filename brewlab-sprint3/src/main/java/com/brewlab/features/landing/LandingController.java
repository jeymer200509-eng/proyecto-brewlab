package com.brewlab.features.landing;

import com.brewlab.domain.catalog.BrewMethodCatalog;
import com.brewlab.domain.sensory.OriginalFlavorTaxonomy;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controlador público de la Landing Page de BrewLab ({@code GET /}).
 * Presenta el propósito científico del laboratorio, el ciclo de 6 etapas,
 * los módulos funcionales (HU-01 a HU-20) y el acceso directo al inicio de sesión o registro.
 */
@Controller
public class LandingController {

    @GetMapping("/")
    public String landing(Model model) {
        model.addAttribute("pageTitle", "BrewLab — Laboratorio Digital de Café de Especialidad");
        model.addAttribute("methodsCount", Integer.valueOf(BrewMethodCatalog.all().size()));
        model.addAttribute("descriptorsCount", Integer.valueOf(OriginalFlavorTaxonomy.defaultDescriptors().size()));
        model.addAttribute("familySectors", OriginalFlavorTaxonomy.buildFamilySectors(OriginalFlavorTaxonomy.defaultDescriptors()));
        return "landing/index";
    }
}
