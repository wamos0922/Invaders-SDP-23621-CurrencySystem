# Process Review and Workflow Redesign

**Team:** GoG (9 members) · **Project:** Space Invaders extension (CSE2024) · **Jira:** project `GOG` (gog-spaceinvaders.atlassian.net)
**Date of review:** 17 Nov 2026 · **Written by:** Haikal (team lead) · **Status:** in progress, see the checklist in section 8

---

## 1. Purpose

This document records how we reviewed our own project workflow on 17 Nov 2026, what we found wrong, what we decided to change and why, and what evidence we keep. It is both a team record and the basis for the "best practice / what we did wrong and would change" part of our final presentation (8 Dec 2026).

## 2. Context

- Nine members, each owning their own features (no sub-squads in this second half).
- Game: Space Invaders extension with game modes (endless and story), bigger game screen, enemy and boss variants, level-up cards, stamina, shards and challenges, and a story where the planet changes at certain levels.
- Tracking: Jira project `GOG`. Code: our own GitHub repo, with PRs into `main`.
- Final presentation: **8 Dec 2026**. At the time of the review, 21 days remained.

## 3. What we are evaluated on

After a conversation with Prof. Lee on 17 Nov 2026 we wrote down the evaluation criteria as we understood them.

**Individual**
- All lab submissions, problem analysis and self-reflection.
- Team project contribution as shown in Jira and GitHub. A member who never appears in Jira is treated as having done no implementation, so testing, implementation, planning and documentation all have to be visible in Jira.

**Group**
- Project management as shown in Jira and Git: how work was broken down (WBS), how roles were divided, and who was assigned what.
- The process we claim must be visible. If we say Scrum but Jira shows no Scrum process, we are not showing an agile process. Another form (for example a whiteboard) is acceptable if we can show it.
- A README that states each member's role and what they did, in case Jira does not show it perfectly.
- Static analysis (if used): the tool, extensions and analysis must be presented and submitted.
- Code reviews visible on PRs or in CI, and tests visible on GitHub.
- A presentation of what we did, our best practices, or what we did wrong and would change.

**How we plan to show each item**

| Criterion | Where it will be visible |
|---|---|
| Individual work in Jira | Every member has their own tickets, with PRs linked |
| Planning, WBS, roles | Epics, features, subtasks, assignees and due dates in Jira |
| Process (Scrumban) | Board columns, WIP limit, weekly check-in notes (section 12) |
| Roles in README | README roles table |
| Static analysis | Ticket GOG-68, report and screenshots in `docs/process/` |
| Reviews and CI | PR reviews on GitHub, links in tickets |
| Testing | Plain Java tests in `tests/` by feature owners, run by the CI `tests` job; full playthrough with bug subtasks (GOG-153) and test plan and report (GOG-154) by the tester |
| Presentation | Checklist in GOG-66 |

## 4. Starting state (17 Nov 2026)

We reviewed every ticket in the project. At the time of the first review there were 47 tickets (GOG-4 to GOG-52). During the review, 10 more stamina subtasks (GOG-53 to GOG-62) were added by Amani, so the full before-snapshot has 57 tickets. The full list is in [`process/jira-snapshot-2026-11-17.md`](process/jira-snapshot-2026-11-17.md).

Key facts at the time:
- Only 8 of the 47 original tickets were Done.
- The board had **no sprints**. Jira reported that the board does not support them, so it behaved like a loose Kanban board. It was not Scrum.
- The board had the columns Idea, To Do, In Progress, In Review and Done. In Review was empty, and there was no Testing column.
- Open (not Done) tickets per person at 14:37: Amani 12 (including the 10 new subtasks), Muizzuddin 7, Ikhwan 5, Asyrafuddin 5, Wafi 1, Nikmar 1, Imran 0, Haikal 0, **tester (Akif) 0**.
- Between 14:40 and 14:41, all 10 stamina subtasks (GOG-53 to 62) were moved to Done, and Muizzuddin moved GOG-35 and GOG-37 to In Progress. So the 14:37 snapshot and the later screenshots differ. See [`process/workload-analysis-2026-11-17.md`](process/workload-analysis-2026-11-17.md) for the current picture.
- 15 tickets had no assignee.
- No testing, documentation or static-analysis tickets existed.

## 5. Problems we found

1. **No visible process.** No sprints, no WIP limit, an unused In Review column and no Testing column, so Jira would not support a claim of Scrum.
2. **Uneven workload.** One member had 7 open tickets (Muizzuddin) while others had 0 or 1.
3. **Unassigned work.** 15 tickets had no owner.
4. **The tester had no tickets,** so he would appear to have done nothing in Jira.
5. **No testing or documentation work was planned in Jira.** Under the evaluation rules, work that is not in Jira can be treated as not done.
6. **Messy hierarchy.** Some tickets sat under the wrong parent, and several epics still showed "Idea" while containing finished work.
7. **Leftovers.** One ticket (GOG-36) was titled "cancel", and five shard-design tickets (GOG-39 to 43) were near-duplicates of one task.
8. **A missing ticket.** Free-roam movement in endless mode was Imran's responsibility but had no ticket.

## 6. Decisions

**Process: Scrumban.** We chose Scrumban over pure Kanban or Scrum.
- Pure Kanban would give us flow but little evidence of planning and review.
- Scrum would need sprints turned on and committed scope, which is hard with 21 days left and uneven feature sizes.
- Scrumban keeps the Kanban board with WIP limits, and adds a short weekly planning and review. That gives us three weekly cycles (17-23 Nov, 24-30 Nov, 1-7 Dec) and a written check-in each week as process evidence.

**Testing: shared, not a one-person job.**
- Each feature owner writes unit tests for their own logic (we planned JUnit like the CSE2024 labs, but in practice the tests are plain Java programs with their own `main()` and `check()` helper in `tests/`, and CI runs them).
- The tester owns the bigger picture: the test plan and checklist, weekly playtests, bug tickets and the final test report.
- We cap the tester at about 4-5 tickets to avoid overload and last-week crunch. On 2 Dec 2026 the tester (Akif) has three open tickets: GOG-68 (static analysis), GOG-153 (full playthrough) and GOG-154 (test plan and report). His earlier boss review ticket GOG-87 and the endless playtest ticket GOG-144 were both merged into GOG-153 (GOG-144 on 2 Dec, 12:49 KST), so one playthrough covers both. He is also the first reviewer on every PR, so his load is the main risk in the last week.

**Documentation: one epic, one ticket.** Docs get their own epic (GOG-63) so the work is visible in Jira. We first created four child tickets, then merged them into a single task (GOG-66) with a checklist, the same style as GOG-6. One ticket is easier to keep up to date, and GOG-64, 65 and 67 were deleted as duplicates.

**Static analysis: one ticket, not an epic.** It is a small job (run it, fix the top findings, write a summary), so it is a single ticket (GOG-68). The quality epic GOG-20 was later merged into GOG-63 (23 Nov 2026).

**Final week: prove the game works, no new features (2 Dec 2026).** After reading the code review and two team briefings, we agreed on the direction: do not add features to compete; finish the existing ones, test them, and keep honest records. Details:
- Scope is cut early, not on 4 Dec. On 2 Dec the Endless extras GOG-133 and GOG-134 (flank spawns and warning arrows) and GOG-121 (power-up balancing) were closed, and GOG-144 was merged into GOG-153. A ticket that will not make the freeze is closed with a comment.
- We do not restructure the packages or split the large classes (`GameScreen`, `DrawManager`, `Core`) before 8 Dec. The review recommended it as a later step; since the evaluation ends on 8 Dec and the risk of breaking the build is high, it is not done. It is listed as a known limitation instead.
- We do not move the tests to JUnit, and we do not add Maven or Gradle now.
- Evidence must be real: no invented test results, analysis numbers or backdated notes. Test cases that were not run are marked "Not run", never "Pass".
- The 2 Dec review notes about competitor teams are subjective and unverified, so they are not used in the slides or in this document.

**Epics (renamed 2 Dec 2026).** GOG-18 "Game Mode" was renamed **"Endless mode and game systems"**, because it holds the Endless run, level-up cards, stamina, achievements and file selection, not Story. The three feature epics are now:
- **GOG-18 Endless mode and game systems** (in progress): how a run is played in Endless, plus stamina, cards and achievements.
- **GOG-19 Story and enemies** (done): story planets, levels, enemy variants and bosses.
- **GOG-70 Progression: shards, upgrades and customization** (done): what the player earns and spends outside a run (shards, skill tree, customize, ship upgrades).

## 7. Scrumban working agreement

**Board columns:** Idea → To Do → In Progress → In Review → Done
(*In Review* already exists but was unused. We cancelled the separate *Testing* column on 26 Nov 2026: testing happens in In Review, where the author runs the game and the reviewer playtests.)

**Rules**
- **WIP limit:** at most 3 tickets In Progress per person (raised from 2 at Team Meeting #2, 25 Nov 2026).
- **Weekly planning:** at the start of each week we choose what moves from Idea to To Do. Nothing is committed beyond that week.
- **Weekly review and retro:** at the end of each week we note what finished, what slipped and what to change.
- **Every ticket** has one owner, a due date, and a parent epic or feature. (Checked on 1 Dec 2026: every open ticket meets this.)
- **Ticket types:** a *Feature* adds something the player can do or see; a *Task* is team work that does not change the game (testing, documentation, analysis); a *Subtask* is one piece of a feature or task. Jira cannot nest subtasks, so a ticket that needs subtasks must be a Feature or Task.
- **Closing tickets we will not do:** duplicate or dropped tickets are closed with a comment that says why (duplicate of / dropped by team decision), not deleted, so the history stays visible.
- **Dependencies:** when one ticket needs another's work, we add a Jira "blocks" link instead of making it part of the other ticket's "Done when".
- **Priority labels:** Must, Should or Stretch. Challenge modes, shard space and the skill tree are Stretch. The core game ships first.
- **Definition of Done:** the `pr-title` check and CI are green (build, smoke test and `tests/`) and the game runs; the owner added or updated a test in `tests/` for their own logic; the PR is reviewed by one of the three reviewers (never the author) and the approval says what was checked; the ticket key (for example `GOG-13`) is in the branch and PR title; merged with a merge commit; screen work is reachable from the menu and exits with ESC. Full list in `CONTRIBUTING.md`.
- **Git conventions** (details in `CONTRIBUTING.md`): branch `GOG-<number>-<short-feature>` (key in uppercase so Jira links it); commit `<type>: <subject>` with optional `Refs GOG-<n>` footer; PR title `<type>: <subject> (GOG-<n>)`, checked by the `pr-title` workflow; merge commit (decided 26 Nov 2026, not squash).
- **Reviewers (agreed by the team, 23 Nov 2026):** three people review PRs, in this order of priority: Akif (main reviewer and tester), Ikhwan (wam, 2nd), Haikal (3rd). The author requests Akif first; if Akif is unavailable or is the author, Ikhwan; then Haikal.
- **PR size:** one feature per PR, about 500 changed lines or fewer (raised from 400 at Team Meeting #2, 25 Nov 2026).
- **Feature freeze:** 4 Dec 2026, agreed by the whole team. After that, PRs are bug fixes, tests and docs only.
- **Quality:** feature owners add tests in `tests/` (run by CI); static analysis is run once before the final week (GOG-68).

## 8. Changes and status

Update this list as work is done. Last updated 2 Dec 2026, 13:15 KST (Team Meeting #3, the 1 Dec Jira cleanup, and the 2 Dec scope cuts and ticket changes; statuses checked against Jira).

**Done**
- [x] Documentation epic **GOG-63** created, with one task **GOG-66** (checklist for README, process notes and presentation). GOG-64, 65 and 67 were deleted as duplicates.
- [x] Static analysis ticket **GOG-68** created under GOG-20 (unassigned for now).
- [x] Free-roam movement ticket **GOG-69** created for Imran, under GOG-7.
- [x] "Progression" epic **GOG-70** created (Ikhwan); GOG-32 to 34 moved under it.
- [x] Team informed of the reassignment plan; no objections raised (confirmed by Haikal, 17 Nov 2026).
- [x] Reassignments applied (section 9). GOG-46, 48 and 49 were moved back to Ikhwan, and GOG-50 to 52 back to Amani, after review.
- [x] Every non-epic ticket now sits under an epic. The project has 6 epics.

**Team Meeting #2 (25 Nov 2026)**
- [x] Decided: WIP limit raised from 2 to 3 tickets In Progress per person.
- [x] Decided: PR size limit raised from 400 to 500 changed lines.
- [ ] Still open from the meeting: assign an integration owner. (Due dates for the boss tickets are no longer needed for the finished work: the boss tickets in GOG-74 to 86 were done by 27 Nov.)

**Team decisions (26 Nov 2026)**
- [x] Merge method is a merge commit, not squash.
- [x] The Testing column is cancelled; testing happens in In Review.
- [x] Feature freeze on 4 Dec 2026, agreed by everyone.
- [x] Reviewer order is the same in every document: Akif, then Ikhwan (wam), then Haikal.

**Team decision (27 Nov 2026)**
- [x] The challenge and shard tickets moved to 2 Dec 2026, so the fundamental parts of the game (Asyrafuddin, Nik Ammar, Wafi) could be completed first.

**Team Meeting #3 (1 Dec 2026, last team meeting; Prof. Lee attended)**
- [x] Level-up card tickets restructured: GOG-117 to 122 are now subtasks of the card feature GOG-9. GOG-114 to 116 covered the same work, so they were closed as duplicates with a comment (not deleted).
- [x] Card rule written in GOG-9: a choice of 1 of 3 cards after every 5 cleared waves; the old five-wave diamond checkpoint is removed and diamonds are banked once at the end of the run (GOG-141).
- [x] Stretch tickets dropped before the freeze: GOG-136 (wave modifiers) and GOG-140 (endless music and SFX), closed with a "dropped by team decision" comment.
- [x] Achievements grouped under GOG-96: GOG-143 (endless achievements) moved under it, and Wafi added GOG-148 (story and boss achievements).
- [x] Slides and rehearsal stay as checklist items in GOG-66, not separate tickets.
- [x] New testing tickets for Akif under GOG-63: GOG-153 (full playthrough and bug fixing, due 5 Dec) and GOG-154 (test plan and test report, due 6 Dec). Bugs found are logged as subtasks of GOG-153 (section 11).
- [x] GOG-87 (boss review and playtest) merged into GOG-153, which covers story levels 1-40 and all four bosses, and closed with a comment (2 Dec).

**Jira cleanup (1-2 Dec 2026)**
- [x] Finished work that was still open was closed: GOG-7, 93, 94, 95, 106, 117, 123 and 141.
- [x] GOG-112 ("Cancel") removed; GOG-123 renamed "Enemy Variant System (Endless)" so it is not confused with GOG-8.
- [x] GOG-87 moved under GOG-63 (it had no parent) before it was closed.
- [x] Due dates set on the 22 open tickets that had none. Every open ticket now has an owner, a due date and a parent.
- [x] Dependency links: GOG-132 blocks GOG-143 (endless achievements use its wave and boss counts); GOG-6 and GOG-8 block GOG-148 (both already Done). GOG-132's "Done when" now only needs GOG-141 and GOG-142.
- [x] GOG-103 (tests in CI) changed from Feature to Task, to match the ticket-type rule (section 7).
- [x] Wrong ticket keys explained in comments: the Play tab menu work was branched under GOG-113 (story stamina) instead of GOG-127 (explained by Ikhwan on GOG-127), and the menu backgrounds under GOG-114 instead of GOG-128 (explained on GOG-114).
- [x] GOG-70 (Progression epic) is Done (1 Dec).

**Scope and ticket changes (2 Dec 2026, before the freeze)**
- [x] GOG-144 (endless playtest and balance, Akif) merged into GOG-153 and closed with a comment, the same way as GOG-87 (12:49 KST).
- [x] GOG-122 (card system integration testing, Amani) moved from GOG-9 to GOG-153 and renamed "Test: card system integration and bug fixes (Endless)". It is a test subtask, not a bug, and stays due 5 Dec.
- [x] Cut and closed to protect the freeze: GOG-133 (flank spawns) and GOG-134 (flank warning arrows) under GOG-130, and GOG-121 (power-up balancing) under GOG-9. GOG-130 (wave director) is still open, now with only the wave-50 cap (GOG-135, assigned to Imran, checked in Jira on 2 Dec 13:20 KST).
- [x] GOG-153 description updated: bug subtasks use the title `Bug: <what goes wrong> (<mode or screen>)` and a fixed description template (where, version, steps to reproduce, what happened, what should happen, screenshot or log, how often, severity). It also says GOG-122 counts as part of the playthrough, and "Done when" now includes GOG-122.
- [x] Epic GOG-18 renamed "Endless mode and game systems" with a new description (see section 6).
- [x] Closed on 2 Dec: GOG-98 (health bar), GOG-119 (offensive cards), GOG-97 (gameplay UI polish), GOG-126 (menu redesign), GOG-139 (endless HUD), GOG-151 (power-up icons).

**Still to do**
- [x] Close or remove GOG-36 ("cancel"): no longer in Jira.
- [x] GOG-70: no longer needed, the epic is Done.
- [x] Decided the tool for static analysis: SpotBugs 4.8.6, with IntelliJ inspections and metrics as extra evidence. GOG-68 is owned by Akif.
- [ ] Static analysis (GOG-68, Akif, due 3 Dec): **In Progress** in Jira (checked 3 Dec 2026). The fixes and report are merged into `main`; findings went from 248 to 233 (high 25 to 20). See [`process/static-analysis-report.md`](process/static-analysis-report.md).
- [ ] Static analysis follow-up: confirm the game was started once after the fixes, then close GOG-68.
- [ ] Decide which remaining Endless and achievement tickets are kept or cut before 4 Dec: GOG-130, GOG-131, GOG-137, GOG-143 and GOG-148 (Wafi has four tickets, all To Do on 2 Dec; GOG-143 depends on GOG-132).
- [ ] README: it still says Java 7 and has no build or run steps; the game needs Java 17 (CI uses 17). Fix with the final README update (GOG-66, due 4 Dec).
- [ ] Coin purchase saving (found while reading the code, not reproduced): a purchase can be saved even when the coin balance fails to save. Decide whether to fix before the freeze or list it as a known issue; if it is found in the playthrough, log it as a bug subtask of GOG-153.
- [ ] Untick the "Play and check" boxes in GOG-153 until the real playthrough is done (they were ticked before the freeze).
- [ ] Update the epic name "Game Mode" wherever it appears in the README and the slides.
- [ ] Set the WIP limit to 3 in Jira (In Review already exists and is where testing happens; the Testing column was cancelled).
- [ ] Agree whether parent tickets count toward the WIP limit. Proposed: only work tickets count (subtasks, and tasks or features without subtasks); parents and epics do not.
- [x] CI `tests` job added (GOG-103, 26 Nov); the tests that cannot run on CI are excluded (section 11).
- [x] Add due dates (done 1 Dec).
- [ ] Add Must / Should / Stretch labels (no ticket uses them yet).
- [x] Create the tester's tickets: GOG-68, GOG-144, GOG-153 and GOG-154 were assigned to Akif (GOG-144 was merged into GOG-153 on 2 Dec).
- [ ] Create a ticket to fix the two stale tests (`EffectIntegrationTest`, `TwoHitEnemyTest`).
- [ ] Small Jira fixes (GOG-151 is now Done): the endless background work was branched under the parent GOG-131, so check whether GOG-137 is finished; the 1 Dec comment on GOG-109 should point to GOG-141, not GOG-109.
- [x] Merging GOG-39 to 43 is no longer needed: all five were finished on 22 Nov.
- [x] GOG-35 (story visuals and sound) was finished by Muizzuddin on 27 Nov.

## 9. Reassignments

**Status: applied on 17 Nov 2026.** Tickets moved out of the first plan are marked in the last column.

| Ticket | Summary | From | To | Note |
|---|---|---|---|---|
| GOG-30 | Enemy variants 36-39 | Muizzuddin | Nikmar | |
| GOG-31 | Tutorial level | Muizzuddin | Wafi | |
| GOG-38 | Level completion rewards | Ikhwan | Imran | |
| GOG-39 to 43 | Shard rarity designs | unassigned | Wafi | merge still optional |
| GOG-44, 45 | Weekly and daily challenge modes | unassigned | Imran | |
| GOG-46 | Challenge mode reset scheduling | unassigned | Ikhwan | first planned for Imran, moved back |
| GOG-47 | Nerfed boss variants | unassigned | Nikmar | |
| GOG-48, 49 | Shard space mode | unassigned | Ikhwan | first planned for Haikal, moved back |
| GOG-50 to 52 | Equipment slots and skill tree | unassigned | Amani | first planned to be split, kept with the feature owner |
| GOG-69 | Free-roam movement in endless mode | missing | Imran | new ticket |
| GOG-16 | Fight every boss at the end | unassigned | unassigned | Stretch |
| GOG-35 | Story visuals and audio | Muizzuddin | Muizzuddin | not moved yet |

**Open tickets per person** (epics not counted; checked in Jira at 17:00 KST)

| Person | Open now |
|---|---|
| Ikhwan | 7 (GOG-10, 32, 33, 34, 46, 48, 49) |
| Wafi | 7 (GOG-14, 31, 39 to 43) |
| Muizzuddin | 5 (GOG-6, 23, 35, 36, 37; GOG-36 is to be closed) |
| Amani | 5 (GOG-9, 11, 50, 51, 52; the 10 stamina subtasks are Done) |
| Asyrafuddin | 5 (GOG-8, 26 to 29) |
| Imran | 4 (GOG-38, 44, 45, 69) |
| Nikmar | 3 (GOG-15, 30, 47) |
| Haikal | 1 (GOG-66) |
| Tester (Akif) | 0, on hold |
| Unassigned | 2 (GOG-16, GOG-68) |

Before the changes, 15 tickets were unassigned and Wafi and Nikmar had one ticket each (see [`process/workload-analysis-2026-11-17.md`](process/workload-analysis-2026-11-17.md)). Ikhwan and Wafi are now the highest, so we watch them in the weekly check-in.

## 10. Team roles

| Member | Role in the second half | Main work |
| --- | --- | --- |
| Haikal Fiqri | Team lead, Jira admin | Jira setup and workflow, git rules, PR template, process docs, tests in CI, mode selection menu, animated main menu |
| Zarith Imran | Game modes | Endless and story modes, free-roam movement, level completion rewards, daily and weekly challenges, endless run summary and best wave, endless wave director |
| Aqil Amani | Level cards and stamina | Stamina system, endless level-up cards (card system, selection screen, power-up cards) |
| Ikhwan Zarif | Progression | Shards, skill tree, customize screens, Shard Space mode, challenge rewards, menu redesign |
| Muizzuddin | Story mode | Story script, story menu, planet progression, visuals and sound, level selection, difficulty and reward balancing, story stamina, level completion screen |
| Wafi | Story content | Planet backgrounds, tutorial level, shard designs, Shard Space and endless backgrounds, achievements |
| Asyrafuddin | Enemies and bosses | Enemy design and gameplay for levels 1-9 and 21-29, bosses at levels 10 and 30, endless enemy and boss systems, weaker story bosses in challenges |
| Nik Ammar | Enemies and bosses | Enemy design and gameplay for levels 11-19 and 31-39, bosses at levels 20 and 40, Shard Space boss and enemies |
| Akif | Tester and main PR reviewer | PR review and playtest, static analysis, full playthrough, test plan and report |

The README roles table should be updated to match this one (GOG-66).


## 11. Testing and quality plan

- **Unit tests:** each feature owner tests their own logic with a plain Java test in `tests/` (own `main()` and `check()` helper, not JUnit; arrange-act-assert order, with the steps labelled in only some files). CI compiles and runs all of them. Amani's stamina tests (GOG-59, GOG-62) are the first example.
- **Tests CI skips:** `EffectIntegrationTest` and `TwoHitEnemyTest` are stale (they read level settings that no longer exist), and `test.StoryTest` is an interactive playtest. CI excludes these three on purpose; fixing the two stale tests is a follow-up under GOG-63 (no ticket yet).
- **Local check (1 Dec 2026, 01:35 KST):** `main` compiled, all 47 tests that CI runs passed, and the game reached the profile selection screen with no exception (run on Java 21 with the same exclusions; CI uses Java 17).
- **Test plan and report (GOG-154, Akif):** the plan (what is tested, how, and what counts as a pass) by 4 Dec, before the playthrough; the report (CI results, PR reviews, playthrough bugs, static analysis summary, known issues) by 6 Dec. Both saved in `docs/testing/` and linked from the README and GOG-66.
- **Full playthrough (GOG-153, Akif, after the 4 Dec freeze, due 5 Dec):** every mode and menu on the latest `main` (story levels 1-40 and all four bosses, endless, challenges, Shard Space, shop and customize, stamina, pause and ESC), with no "Exception" in the log. It replaces the weekly playtests, which were not done, and includes the boss checks from GOG-87 and the endless playtest to wave 25 or more from GOG-144. Amani's card integration testing (GOG-122) is a subtask of GOG-153.
- **Bugs found:** one **subtask of GOG-153 per bug**, titled `Bug: <what goes wrong> (<mode or screen>)` (for example `Bug: Coins not saved after buying an item (Shop)`), with where and which version was tested, steps to reproduce, what happened, what should happen, a screenshot or log, how often it happens and its severity (the template is in the GOG-153 description), assigned to the owner of that feature and due before 7 Dec. The fix PR uses the bug subtask's key. Very small issues from the same owner may share one subtask; bugs that will not be fixed in time are closed with a "won't fix" comment.
- **Code review:** every PR is reviewed by Akif, Ikhwan or Haikal (in that priority), never the author; reviews stay on GitHub, with P1-P5 priority tags (see `CONTRIBUTING.md`).
- **Static analysis (GOG-68):** SpotBugs 4.8.6 reads the compiled code and warns about risky patterns without running the game, so it is separate from the unit tests (which run the code). Before (commit `31ddc02`): 248 findings (25 high, 97 medium, 126 low). After the small fixes: 233 (20 high, 87 medium, 126 low), with no new findings; repository tests 75 passed, 0 failed, 3 skipped, both before and after. IntelliJ metrics are extra evidence. Triage and limits are in [`process/static-analysis-report.md`](process/static-analysis-report.md), which is to be linked from the test report (GOG-154).
- **Order of the testing work:** GOG-68 static analysis (3 Dec), test plan (4 Dec), full playthrough GOG-153 (5 Dec), test report (6 Dec). The test report includes the static analysis summary, so GOG-68 must be done first.
- **Known limitations (to list in the test report):** the main classes are large (`GameScreen`, `DrawManager`, `Core`) and several settings are static, because a full restructure is not done before 8 Dec; the two stale tests are still excluded from CI; green CI and the startup smoke test do not prove a full playthrough.
## 12. Weekly check-in log

Fill in at the end of each week. Weeks 1 and 2 were filled from Jira (resolution dates, KST): week 1 on 26 Nov 2026 and week 2 on 1 Dec 2026. Week 3 is filled up to 2 Dec 2026, 13:15 KST.

### Week 1 (17-23 Nov)
- **Planned (moved to To Do):** the open tickets after the 17 Nov reassignments (section 9). Jira has no sprints, so the plan was not recorded as a separate step.
- **Finished (27 tickets):**
  - Imran: GOG-7 (game modes), GOG-12 (screen sizes), GOG-69 (free-roam movement)
  - Amani: GOG-11 (stamina system) and its subtasks GOG-53 to 62, GOG-71, GOG-72. GOG-54 to 62 were closed together on 17 Nov (see section 4).
  - Muizzuddin: GOG-24 (story script), GOG-37 (story menu), GOG-73 (file selection)
  - Wafi: GOG-39 to 43 (five shard designs)
  - Asyrafuddin: GOG-26 (enemy design, levels 1-9)
  - Nikmar: GOG-84 (enemy gameplay, levels 11-19)
  - Ikhwan: GOG-50 (items page)
  - Haikal: process review and Jira restructure (PR #14, GOG-63 and GOG-66 created, reassignments) and the git rules (PR #25); no Jira ticket of his own was resolved this week.
- **Slipped and why:** GOG-10, 14, 23, 27, 28, 30, 31, 33, 38, 51 and 52 were open on 17 Nov and finished in week 2. Wafi and Ikhwan started the week with 7 open tickets each, the highest in the team. New work was also added mid-week (boss tickets GOG-74 to 86 on 22 Nov, skill tree tickets GOG-88 to 91 on 23 Nov). Most reviews and merges landed on 24-25 Nov (PRs #35 to #38). The tester's tickets (GOG-68, GOG-87) were not started.
- **Change for next week:** reviewer order agreed (Akif, Ikhwan, Haikal) and git conventions written in `CONTRIBUTING.md` and the PR template (23 Nov); GOG-20 merged into GOG-63.

### Week 2 (24-30 Nov)
- **Planned:** boss and enemy tickets (GOG-74 to 86), skill tree (GOG-88 to 91), polish tickets (GOG-96 to 101), daily challenge (GOG-102), and the docs tickets GOG-92 to 95 (created 23 Nov).
- **Finished (48 tickets):**
  - Ikhwan: GOG-10 (shard wallet), GOG-33, GOG-51, GOG-52 (customize screens), GOG-34 and GOG-88 to 91 (skill tree, converter, ship abilities), GOG-46, GOG-48, GOG-49 (challenge rewards, Shard Space), GOG-127 to 129 (menu redesign)
  - Asyrafuddin: GOG-8 (enemy variants and bosses), GOG-28, GOG-85 (levels 21-29), GOG-74, GOG-78 (boss, level 10), GOG-76, GOG-81 (boss, level 30), GOG-124, GOG-125 (endless enemy and boss systems)
  - Nikmar: GOG-27, GOG-30 (enemy design), GOG-86 (enemy gameplay, levels 31-39), GOG-75, GOG-79 (boss, level 20), GOG-77, GOG-82 (boss, level 40)
  - Imran: GOG-38 (level completion rewards), GOG-44, GOG-45, GOG-102 (weekly and daily challenges), GOG-104, GOG-109, GOG-110 (challenge and endless fixes)
  - Muizzuddin: GOG-6 (story mode planet progression), GOG-23 (story level config), GOG-35 (visuals and sound), GOG-105 (difficulty rebalancing), GOG-111 (level selection), GOG-113 (story mode stamina)
  - Wafi: GOG-14 (planet backgrounds), GOG-31 (tutorial level)
  - Haikal: GOG-92 (git rules), GOG-103 (tests in CI)
- **Slipped and why:** the challenge and shard work still open (GOG-32, GOG-47, GOG-106 to 108) was moved to 2 Dec on 27 Nov, so the fundamental parts could come first. The docs tickets GOG-93 to 95 are still In Review, past their due dates. The healthbar redesign (GOG-98, due 28 Nov) and the parent ticket GOG-7 (due 17 Nov) are also still open. The tester's tickets GOG-68 (static analysis) and GOG-87 (review and playtest) are still To Do.
- **Change for next week:** Team Meeting #2 (25 Nov) raised the WIP limit to 3 and the PR size to about 500 lines. On 26 Nov the team chose merge commits, cancelled the Testing column, and set the feature freeze for 4 Dec.

### Week 3 (1-7 Dec)
- **Planned (46 tickets open on 1 Dec, before Team Meeting #3; feature freeze 4 Dec):**
  - Haikal: GOG-66, GOG-93 to 95 (docs), GOG-135, GOG-138, GOG-139 (endless wave cap, banner, HUD)
  - Amani: GOG-9 and GOG-114 to 122 (level-up cards)
  - Imran: GOG-7, GOG-130 to 134 (endless waves, visuals and records), GOG-141, GOG-142
  - Muizzuddin: GOG-97 to 101 (UI and progression polish), GOG-112 (titled "Cancel")
  - Wafi: GOG-96, GOG-143 (achievements), GOG-106 (Shard Space backgrounds), GOG-137 (endless backgrounds)
  - Akif: GOG-68 (static analysis), GOG-87 (review and playtest), GOG-144 (endless playtest and balance)
  - Ikhwan: GOG-32 (shard obtain methods), GOG-126 (menu redesign)
  - Asyrafuddin: GOG-47 (nerfed challenge bosses), GOG-123 (enemy variant system)
  - Nikmar: GOG-107, GOG-108 (Shard Space boss and small enemies; 108 is Stretch)
  - Unassigned: GOG-136 (wave modifiers), GOG-140 (endless music and SFX)
- **Team Meeting #3 (1 Dec):** see section 8 for the decisions. Prof. Lee attended.
- **Finished so far (23 tickets, 1 Dec to 2 Dec 00:50):** duplicates (GOG-114 to 116), dropped tickets (GOG-136, 140), the merged GOG-87 and epics are not counted.
  - Ikhwan: GOG-32 (shard obtain methods), GOG-145 to 147, GOG-149, GOG-150 (menu redesign batch 2: achievements hall, high scores and settings, shop, customize, items page)
  - Muizzuddin: GOG-99 (level reward balancing), GOG-100 (level completion screen), GOG-101 (level transitions)
  - Imran: GOG-7 (game modes, parent), GOG-141 (run summary, diamonds banked at the end), GOG-142 (best wave per profile)
  - Asyrafuddin: GOG-47 (weaker story bosses in challenges), GOG-123 (endless enemy system, parent), GOG-152 (level 40 boss kept for story mode only)
  - Amani: GOG-117 (card data and upgrades), GOG-118 (card selection screen and endless hookup)
  - Nikmar: GOG-107 (Shard Space boss), GOG-108 (Shard Space enemies, Stretch)
  - Wafi: GOG-106 (Shard Space backgrounds)
  - Haikal: GOG-93 to 95 (process document, PR and commit templates, README and team page)
- **Open on 2 Dec, 00:50 (26 tickets, epics not counted):**
  - Amani: GOG-9 (cards, parent), GOG-119 to 122 (offensive and defensive cards, balancing, testing). The first offensive cards are merged; GOG-119 is still In Progress.
  - Imran: GOG-130 to 134 (wave director, endless visuals, run end, side spawns, warning arrows)
  - Asyrafuddin: GOG-138, GOG-139 (wave banner, endless HUD; taken over from Haikal at Haikal's request; both Done by 2 Dec 12:25 KST)
  - Imran: GOG-135 (wave-50 cap): moved from Asyrafuddin to Imran and placed under GOG-130 (checked in Jira, 2 Dec 13:20 KST)
  - Wafi: GOG-96, GOG-137, GOG-143, GOG-148 (achievements, endless backgrounds)
  - Muizzuddin: GOG-97, GOG-98 (UI polish, health bar)
  - Ikhwan: GOG-126, GOG-151 (menu redesign, power-up icons)
  - Akif: GOG-68, GOG-144, GOG-153, GOG-154 (static analysis, endless playtest, playthrough, test plan and report)
  - Haikal: GOG-66 (documentation, slides and rehearsal)
- **Slipped and why (so far):** GOG-98 (health bar) was due 28 Nov and is still In Progress. GOG-135 (wave cap) is due 2 Dec and has not started. GOG-68 (static analysis, due 3 Dec) has not started, so the static analysis evidence is at risk. Some tickets lag behind GitHub: GOG-151 is In Review although its work is merged, and the endless background work was merged under the parent key GOG-131.
- **Update, 2 Dec 13:15 KST:** after reading the code review and two team briefings, we cut more scope: GOG-133, GOG-134 and GOG-121 were closed, GOG-144 was merged into GOG-153 and GOG-122 moved under GOG-153. GOG-98, 119, 97, 126, 139 and 151 were closed. Still open on the game side: GOG-9, 120 (defensive cards), 130, 131, 132, 135, 138, 96, 137, 143 and 148. GOG-68 is still To Do and due 3 Dec.
- **Update, 3 Dec:** the GOG-68 static analysis fixes and report are merged into `main`; the ticket is still In Progress in Jira.
- **Change for this week:** two stretch tickets dropped to protect the core features before the freeze; duplicates closed with comments instead of deleted; every open ticket given a due date; testing work (playthrough, test plan and report) made visible in Jira.
- **What we would do differently:** see the 2 Dec additions in section 14.

## 13. Evidence and screenshots

Save images in `docs/process/images/` and date every file name. The "before" screenshots must be taken **before** the changes in section 8 are applied.

**Before (17 Nov 2026)**
- [x] `process/images/board-before-2026-11-17.png`: the full board (14:41)
- [x] `process/images/list-1-before-2026-11-17.png`, `list-2-2026-11-17.png`, `list-3-2026-11-17.png`: the list view with assignee and status (14:55, after GOG-63 to 68 were added, before any reassignment)
- [x] `process/images/workload-before-2026-11-17.png`: tickets by assignee and status (analysis in [`process/workload-analysis-2026-11-17.md`](process/workload-analysis-2026-11-17.md))
- [x] `process/images/epics-before-2026-11-17.png`: epics still showing "Idea" (14:55)

**After**
- [ ] `board-after-[date].png`: board with the new columns
- [ ] `epics-after-[date].png`: epics including Documentation and quality
- [ ] `workload-after-[date].png`: workload by assignee after reassignment
- [ ] `list-after-2026-12-02.png`: the list view after the 1-2 Dec cleanup (every open ticket with an owner, due date and parent)

**Later**
- [x] Static-analysis results (before and after): [`process/static-analysis-report.md`](process/static-analysis-report.md)
- [ ] PR review examples
- [ ] Test results
- [ ] Weekly check-in notes (section 12)

## 14. What we would do differently

- Define the process and choose the board type on day one, and not claim Scrum without sprints.
- Create testing and documentation tickets together with the feature tickets.
- Give every member (including the tester) visible tickets from the start.
- Review workload per person every week, not only at the end.
- Keep Jira clean as we go: correct parents and statuses, and close cancelled tickets.
- Choose the test framework on day one. We planned JUnit but ended with plain Java test programs, and CI only started running them in the last week.

**Added 2 Dec 2026, from the week 3 cleanup**
- Agree the ticket structure with the feature owner before creating tickets. Two sets of card tickets (GOG-114 to 116 and GOG-117 to 122) were created for the same work and had to be merged.
- Check the ticket key before creating a branch. Some menu work was branched under other members' tickets (GOG-113, GOG-114) and some under a parent ticket (GOG-131), which mixes up who did what.
- Move the ticket when its PR merges. Several tickets stayed In Review or Idea after their work was on `main`, so Jira showed 61% done while the real figure was higher.
- Give every ticket a due date when it is created. On 1 Dec, 22 open tickets had none.
- Decide the stretch cut earlier. GOG-136 and GOG-140 were dropped only 3 days before the freeze.
- Plan the playthrough and test report from the start. GOG-153 and GOG-154 were created 2 days before the freeze, and the weekly playtests never happened.
- Write dependencies as Jira links, not inside another ticket's "Done when" (as first done with GOG-132 and endless achievements).
- Merge overlapping test tickets into the playthrough ticket earlier. GOG-87 and GOG-144 both described the same playtest as GOG-153 and were only merged on 1-2 Dec.
- Cut scope when a ticket is created behind schedule, not 2 days before the freeze: the flank spawns and warning arrows (GOG-133, 134) and power-up balancing (GOG-121) were closed on 2 Dec.
- Name epics for what they really hold. "Game Mode" (GOG-18) ended up holding Endless, cards, stamina and achievements, and was renamed on 2 Dec.
- Start static analysis early. GOG-68 was created on 17 Nov and was still not started on 2 Dec, one day before its due date.

## 15. Links

- Jira project: GOG (gog-spaceinvaders.atlassian.net)
- Before-state snapshot: [`process/jira-snapshot-2026-11-17.md`](process/jira-snapshot-2026-11-17.md)
- Documentation epic: GOG-63 (task GOG-66) · Static analysis: GOG-68 · Playthrough: GOG-153 · Test plan and report: GOG-154 · Quality epic: GOG-20 (merged into GOG-63) · Progression epic: GOG-70 (Done) · Endless mode and game systems epic: GOG-18 (renamed 2 Dec) · Story and enemies epic: GOG-19 (Done)
