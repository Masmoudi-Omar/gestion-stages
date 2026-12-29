package spring.stage.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import spring.stage.service.IStatistiqueService;

/**
 * Tableau de bord des statistiques des stages (espace administrateur).
 */
@Controller
@RequestMapping("/statistiques")
public class StatistiqueController {

    @Autowired
    private IStatistiqueService statistiqueService;

    @GetMapping({ "", "/" })
    public String tableauDeBord(Model model) {
        model.addAttribute("totalStages", statistiqueService.totalStages());
        model.addAttribute("parStatut", statistiqueService.nombreParStatut());
        model.addAttribute("parEntreprise", statistiqueService.nombreParEntreprise());
        model.addAttribute("parEncadrant", statistiqueService.nombreParEncadrant());
        model.addAttribute("progressionMoyenne", statistiqueService.progressionMoyenne());
        return "statistiques/tableauDeBord";
    }
}
