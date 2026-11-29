package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.ComboDTO;
import com.example.movieticketbooking.entity.Combo;
import com.example.movieticketbooking.service.ComboService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin/combo")
public class AdminComboController {

    private final ComboService comboService;

    public AdminComboController(ComboService comboService) {
        this.comboService = comboService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "combos";
    }

    @GetMapping("/list")
    public String listCombos(@RequestParam(defaultValue = "") String q,
                             @RequestParam(defaultValue = "") String status,
                             @RequestParam(defaultValue = "0") int page,
                             Model model) {
        Pageable pageable = PageRequest.of(page, 8, Sort.by(Sort.Direction.DESC, "id"));
        Page<Combo> comboPage = comboService.searchCombos(q, status, pageable);

        model.addAttribute("combos", comboPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", comboPage.getTotalPages());
        model.addAttribute("totalElements", comboPage.getTotalElements());
        model.addAttribute("keyword", q);
        model.addAttribute("statusFilter", status);
        return "admin/combo/list";
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("comboDTO", new ComboDTO());
        model.addAttribute("isEdit", false);
        model.addAttribute("currentImage", null);
        return "admin/combo/form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        try {
            Combo combo = comboService.findById(id);
            ComboDTO dto = new ComboDTO();
            dto.setComboId(combo.getId());
            dto.setName(combo.getName());
            dto.setDescription(combo.getDescription());
            dto.setPrice(combo.getPrice());
            dto.setStatus(combo.getStatus());

            model.addAttribute("comboDTO", dto);
            model.addAttribute("isEdit", true);
            model.addAttribute("currentImage", combo.getImageUrl());
            return "admin/combo/form";
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/combo/list";
        }
    }

    @PostMapping("/save")
    public String saveCombo(@Valid @ModelAttribute("comboDTO") ComboDTO comboDTO,
                            BindingResult result,
                            Model model,
                            RedirectAttributes flash) {
        boolean isEdit = (comboDTO.getComboId() != null);
        if (result.hasErrors()) {
            populateFallback(model, comboDTO, isEdit);
            return "admin/combo/form";
        }
        try {
            comboService.saveCombo(comboDTO);
            flash.addFlashAttribute("successMessage",
                    isEdit ? "Cập nhật combo bắp nước thành công!" : "Thêm combo bắp nước mới thành công!");
            return "redirect:/admin/combo/list";
        } catch (IOException e) {
            model.addAttribute("errorMessage", "Lỗi tải ảnh: " + e.getMessage());
            populateFallback(model, comboDTO, isEdit);
            return "admin/combo/form";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteCombo(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            comboService.deleteCombo(id);
            flash.addFlashAttribute("successMessage", "Xóa combo bắp nước thành công!");
        } catch (IllegalStateException | IllegalArgumentException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/combo/list";
    }

    private void populateFallback(Model model, ComboDTO dto, boolean isEdit) {
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("currentImage", isEdit ? comboService.findById(dto.getComboId()).getImageUrl() : null);
    }
}