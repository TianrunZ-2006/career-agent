package com.zhaotianrun.careeragent;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class CareerAgentController {

    private final CareerAgentService agentService;

    public CareerAgentController(CareerAgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping("/")
    public String index(Model model) {
        if (!model.containsAttribute("careerRequest")) {
            model.addAttribute("careerRequest", new CareerRequest());
        }
        return "index";
    }

    @PostMapping("/analyze")
    public String analyze(
            @Valid @ModelAttribute CareerRequest careerRequest,
            BindingResult bindingResult,
            Model model) {
        if (!bindingResult.hasErrors()) {
            model.addAttribute("result", agentService.run(careerRequest));
        }
        return "index";
    }
}
