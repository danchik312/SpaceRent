package com.example.demo.controller;

import static com.example.demo.repository.Section.*;

import com.example.demo.repository.*;
import com.example.demo.service.BuildingService;
import com.example.demo.service.StaffService;

import org.springframework.dao.DataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
public class WebController {
    private final PropertyRepository repo;
    private final BuildingService service;

    private final StaffService staff;

    public WebController(PropertyRepository repo, BuildingService service, StaffService staff) {
        this.staff = staff;
        this.repo = repo;
        this.service = service;
    }

    @ModelAttribute("maxMonths")
    public int maxMonths() {
        return BuildingService.MAX_MONTHS;
    }

    @ModelAttribute("sections")
    public List<Section> sections() {
        return admin() ? List.of(Section.values()) : List.of(requests, contracts);
    }

    private String loginId() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @ModelAttribute("isAdmin")
    public boolean admin() {
        for (org.springframework.security.core.GrantedAuthority role :
                SecurityContextHolder.getContext().getAuthentication().getAuthorities()) {
            if ("ROLE_ADMIN".equals(role.getAuthority())) return true;
        }
        return false;
    }

    @GetMapping("/manager")
    public String inbox(Model model) {
        return show(requests, model);
    }

    @GetMapping({"/admin", "/admin/"})
    public String dashboard(Model model) {
        if (!admin()) {
            model.addAttribute("adminLogin", true);
            return "login";
        }
        return show(buildings, model);
    }

    @GetMapping("/list/{section}")
    public String show(@PathVariable Section section, Model model) {
        if (section == managers && !admin()) throw new AccessDeniedException("Admin only");
        if (section == buildings) {
            int active = service.activeCount();
            model.addAttribute("available", repo.all(spaces).size() - active);
            model.addAttribute("active", active);
        }
        model.addAttribute("pending", pendingCount());
        model.addAttribute("canEdit", admin());
        model.addAttribute("staffId", loginId());
        model.addAttribute("rows", service.listRows(section, loginId(), admin()));
        model.addAttribute("page", section.name());
        model.addAttribute("fields", section.fields);
        return "index";
    }

    @GetMapping("/building/{id}")
    public String details(@PathVariable String id, Model model) {
        show(spaces, model);
        model.addAttribute("detail", repo.find(buildings, id));
        return "index";
    }

    private Map<String, String> options(Section section, String field) {
        Map<String, String> options = new LinkedHashMap<>();
        for (Map<String, Object> row : repo.all(section)) {
            String id = row.get("id").toString();
            if (section == managers && !staff.enabled(id)) continue;
            options.put(
                    id,
                    id
                            + " · "
                            + (section == spaces ? row.get("building") + " / " : "")
                            + row.get(field));
        }
        return options;
    }

    @GetMapping("/form/{section}")
    public String form(
            @PathVariable Section section, @RequestParam(required = false) String id, Model model) {
        Map<String, Object> data = new HashMap<>();
        if (!admin()) throw new AccessDeniedException("Admin only");
        if (id != null) data = repo.find(section, id);
        else if (section == contracts || section == requests) {
            data.put("started", java.time.LocalDate.now());
        }
        Map<String, Map<String, String>> choices = new HashMap<>();
        choices.put("building", options(buildings, "address"));
        choices.put("space", options(spaces, "unit"));
        choices.put("manager", options(managers, "name"));
        choices.put("tenant", options(tenants, "name"));
        choices.put(
                "kind",
                Map.of(
                        "School",
                        "School",
                        "Commercial",
                        "Commercial",
                        "Residential",
                        "Residential"));
        choices.put(
                "status",
                Map.of(
                        "Pending",
                        "Pending",
                        "Approved",
                        "Approved",
                        "Rejected",
                        "Rejected",
                        "Cancelled",
                        "Cancelled"));
        model.addAttribute("choices", choices);
        Map<String, String> labels = new HashMap<>();
        labels.put("passport", "Passport ID");
        labels.put("level_no", "Floor");
        labels.put("rent", "Monthly rent (KGS)");
        labels.put("area", "Area (m²)");
        labels.put("built", "Year built");
        labels.put("started", "Start date");
        if (section == managers) labels.put("id", "Login (manager ID)");
        model.addAttribute("labels", labels);
        List<String> numbers =
                new ArrayList<>(
                        List.of(
                                "floors",
                                "built",
                                "area",
                                "unit",
                                "level_no",
                                "rent",
                                "capacity",
                                "months"));
        if (section == spaces) numbers.add("id");
        model.addAttribute("numbers", numbers);
        model.addAttribute(
                "needsPassword", section == managers && (id == null || !staff.enabled(id)));
        model.addAttribute("page", section.name());
        model.addAttribute("fields", section.fields);
        Map<String, Object> values = new HashMap<String, Object>();
        for (String field : section.fields) values.put(field, data.get(field));
        model.addAttribute("recordValues", values);
        model.addAttribute("edit", id != null);
        return "form";
    }

    @PostMapping("/save/{section}")
    public String save(@PathVariable Section section, @RequestParam Map<String, String> data) {
        if (!admin()) throw new AccessDeniedException("Admin only");
        boolean edit = Boolean.parseBoolean(data.get("edit"));
        if (section == managers) staff.save(data, edit);
        else service.save(section, data, edit);
        return "redirect:/list/" + section;
    }

    @PostMapping("/delete/{section}")
    public String delete(@PathVariable Section section, @RequestParam String id) {
        if (!admin()) throw new AccessDeniedException("Admin only");
        if (section == managers) staff.remove(id);
        else repo.delete(section, id);
        return "redirect:/list/" + section;
    }

    @ExceptionHandler({
        IllegalArgumentException.class,
        DataAccessException.class,
        java.time.DateTimeException.class
    })
    public String error(
            Exception ex, Model model, jakarta.servlet.http.HttpServletResponse response) {
        response.setStatus(400);
        model.addAttribute(
                "message",
                ex instanceof BuildingService.RentalException
                        ? ex.getMessage()
                        : "Check values, unique IDs and references. Remove dependent records before"
                                + " deleting.");
        return "problem";
    }

    @GetMapping("/")
    public String catalog(Model model) {
        model.addAttribute("rows", service.listRows(spaces, loginId(), false));
        return "catalog";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/apply")
    public String application(
            @RequestParam String space, Model model, jakarta.servlet.http.HttpSession session) {
        Map<String, Object> unit = repo.find(spaces, space);
        String id = service.customerId();
        session.setAttribute("customer", id);
        model.addAttribute("customer", id);
        model.addAttribute("unit", unit);
        model.addAttribute("building", repo.find(buildings, unit.get("building").toString()));
        model.addAttribute("today", java.time.LocalDate.now());
        return "apply";
    }

    @PostMapping("/apply")
    public String submit(
            @RequestParam Map<String, String> data,
            jakarta.servlet.http.HttpSession session,
            org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        String customer = (String) session.getAttribute("customer");
        if (customer == null || !customer.equals(data.get("customer")))
            throw new BuildingService.RentalException("Please reopen the application form.");
        flash.addFlashAttribute("code", service.apply(customer, data));
        flash.addFlashAttribute("customer", customer);
        session.removeAttribute("customer");
        return "redirect:/track";
    }

    @GetMapping("/track")
    public String track() {
        return "track";
    }

    @PostMapping("/track")
    public String lookup(@RequestParam String code, Model model) {
        model.addAttribute("code", code);
        model.addAttribute("result", service.track(code));
        return "track";
    }

    @GetMapping("/manager/pending")
    @ResponseBody
    public long pendingCount() {
        return service.pending(loginId(), admin());
    }

    @PostMapping("/decision")
    public String decide(@RequestParam String id, @RequestParam String status) {
        service.decide(id, status, loginId(), admin());
        return "redirect:/list/requests";
    }
}
