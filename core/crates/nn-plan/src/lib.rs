#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-plan` — plan maths and Jalali calendar (full model in stage 11).
//! Pure math over (plan, usage, now); never touches operator accounts, USSD or SMS.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct PlaceholderPlan;

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn placeholder_compiles() {
        assert_eq!(PlaceholderPlan, PlaceholderPlan);
    }
}
