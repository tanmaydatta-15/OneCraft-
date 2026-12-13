//! Offline Document & Office Templates Catalog owned in Rust (`onecraft-office`).

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
pub struct OfficeTemplate {
    pub id: String,
    pub category: String, // "WORD" | "EXCEL" | "PPT" | "NOTES"
    pub title: String,
    pub subtitle: String,
    pub content: String,
}

/// Built-in 100% offline templates for WordCraft, GridCraft, DeckCraft, and NoteCraft.
pub fn builtin_templates() -> Vec<OfficeTemplate> {
    vec![
        OfficeTemplate {
            id: "word_resume".to_string(),
            category: "WORD".to_string(),
            title: "Modern Resume".to_string(),
            subtitle: "Clean single-page CV layout".to_string(),
            content: "# Full Name\nSoftware Engineer • City, Country\n\n## Experience\n- Senior Engineer — Built offline-first mobile apps in Rust & Kotlin.\n\n## Skills\n- Rust, Kotlin, Jetpack Compose, SQLite, PDF & Media Systems".to_string(),
        },
        OfficeTemplate {
            id: "word_meeting".to_string(),
            category: "WORD".to_string(),
            title: "Meeting Minutes".to_string(),
            subtitle: "Agenda, decisions & action checklist".to_string(),
            content: "# Weekly Sync\n\n## Agenda\n- Milestone review\n- Performance & APK size budget\n\n## Action Items\n- [ ] Finalize Rust core crate tests\n- [ ] Ship arm64-v8a release".to_string(),
        },
        OfficeTemplate {
            id: "word_proposal".to_string(),
            category: "WORD".to_string(),
            title: "Project Proposal".to_string(),
            subtitle: "Executive summary, scope & timeline".to_string(),
            content: "# Project Proposal\n\n## Executive Summary\nDeliver a 100% offline-first document and media studio with zero cloud lock-in.\n\n## Milestones\n1. Rust Core Architecture\n2. Compose UI Shell\n3. Automated CI Builds".to_string(),
        },
        OfficeTemplate {
            id: "excel_budget".to_string(),
            category: "EXCEL".to_string(),
            title: "Monthly Budget".to_string(),
            subtitle: "Income, expenses & =SUM() totals".to_string(),
            content: "Category,Planned,Actual,Diff\nHousing,1200,1200,=B2-C2\nFood,450,390,=B3-C3\nUtilities,180,165,=B4-C4\nTotal,=SUM(B2:B4),=SUM(C2:C4),=SUM(D2:D4)".to_string(),
        },
        OfficeTemplate {
            id: "excel_expenses".to_string(),
            category: "EXCEL".to_string(),
            title: "Expense Tracker".to_string(),
            subtitle: "Daily receipt log with averages".to_string(),
            content: "Date,Item,Amount\n2026-12-01,Groceries,64.50\n2026-12-03,Transit Pass,45.00\n2026-12-06,Books,32.00\nTotal,Average,=SUM(C2:C4)".to_string(),
        },
        OfficeTemplate {
            id: "ppt_pitch".to_string(),
            category: "PPT".to_string(),
            title: "Product Pitch Deck".to_string(),
            subtitle: "Problem, Solution, Architecture & Roadmap".to_string(),
            content: "Slide 1: OneCraft|100% Offline Rust + Compose Suite\nSlide 2: Architecture|8 Rust Core Crates + JNI Bridge\nSlide 3: Privacy|Zero Accounts • Zero Telemetry • GPL-3.0".to_string(),
        },
        OfficeTemplate {
            id: "notes_cornell".to_string(),
            category: "NOTES".to_string(),
            title: "Cornell Study Notes".to_string(),
            subtitle: "Key cues, detailed notes & math lines".to_string(),
            content: "# Topic Notes #study\n\n## Key Questions\n- How does JNI bridge Rust crates to Jetpack Compose?\n\n## Quick Math\n- Target size: 70 + 10 =\n\n## Summary\nRust handles all deterministic core engines offline.".to_string(),
        },
    ]
}

/// Filter offline templates by category (`"WORD"`, `"EXCEL"`, `"PPT"`, `"NOTES"`, or `"ALL"`).
pub fn templates_by_category(category: &str) -> Vec<OfficeTemplate> {
    let target = category.trim().to_ascii_uppercase();
    if target.is_empty() || target == "ALL" {
        return builtin_templates();
    }
    builtin_templates()
        .into_iter()
        .filter(|t| t.category == target)
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn lists_and_filters_offline_templates() {
        assert!(builtin_templates().len() >= 7);
        assert!(templates_by_category("EXCEL").iter().all(|t| t.category == "EXCEL"));
    }
}
