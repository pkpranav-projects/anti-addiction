package dev.momentum.domain.planner

/**
 * Eight complete finite starter paths (Section 11) plus editable generic templates
 * covering every remaining listed interest. Each path includes 2-min, 5-10 min, and
 * 20-60 min steps with a low-energy route and observable saved output.
 */
object StarterCatalog {

    val starterPaths: List<StarterProjectPath> = listOf(
        StarterProjectPath(
            id = "path-android-study-app",
            interestTag = "Programming",
            dreamTitle = "Learn Android",
            projectTitle = "Build a simple study timer",
            desiredOutcome = "A tiny working study timer with one clear screen and tested countdown note.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Shape the first screen",
                    finishCondition = "Main button name and rough layout exist.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Name the main button",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write the first button label a student should see.",
                            output = "One short button label",
                            smallerOption = "Choose between Start and Begin",
                            nextStep = "Sketch what happens after the tap.",
                        ),
                        TaskTemplate(
                            title = "Sketch the first screen",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.OFFLINE,
                            action = "Draw three boxes on paper: timer, button, and break note.",
                            output = "One simple layout note or sketch confirmation",
                            smallerOption = "List just the three elements in order",
                            nextStep = "Test the countdown logic for one session.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Verify the countdown",
                    finishCondition = "Countdown behavior is tested and noted.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Implement and test a countdown",
                            minutes = 40,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.DESK,
                            action = "Build a basic 5-minute countdown and verify pause and reset.",
                            output = "Short test note describing what worked",
                            smallerOption = "Write pseudocode for tick, pause, and stop",
                            nextStep = "Review your finished timer and archive the project.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-learn-ai",
            interestTag = "AI",
            dreamTitle = "Learn AI",
            projectTitle = "Tiny classifier experiment",
            desiredOutcome = "Five labeled examples and one recorded evaluation observation.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Prepare examples",
                    finishCondition = "Use case and 5 labeled examples are saved.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Define one use case",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write one sentence describing what your small classifier sorts.",
                            output = "One-sentence problem statement",
                            smallerOption = "Pick between sorting notes, emails, or bookmarks",
                            nextStep = "Write five labeled examples for that use case.",
                        ),
                        TaskTemplate(
                            title = "Write five labeled examples",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Draft five short inputs paired with their expected label.",
                            output = "Five input -> label pairs",
                            smallerOption = "Write two clear examples and one tricky one",
                            nextStep = "Check how a simple rule or small model handles them.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Run a quick evaluation",
                    finishCondition = "Observations recorded on all five examples.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Evaluate a small local approach",
                            minutes = 20,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.DESK,
                            action = "Test your examples against a simple rule or local model and note mistakes.",
                            output = "Short evaluation observation",
                            smallerOption = "List two mistakes you want the model to avoid",
                            nextStep = "Celebrate finishing the first experiment.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-cybersecurity",
            interestTag = "Cybersecurity",
            dreamTitle = "Learn defensive cybersecurity",
            projectTitle = "Personal backup safety check",
            desiredOutcome = "A safe backup checklist and one verified harmless file restore.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Audit without credentials",
                    finishCondition = "Checklist drafted with zero passwords stored.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Choose one account to review privately",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Name the account type (e.g., email or notes) you will check privately later.",
                            output = "One account category name (no credentials)",
                            smallerOption = "Pick whichever account holds your favorite notes",
                            nextStep = "Draft a safe backup checklist.",
                        ),
                        TaskTemplate(
                            title = "Draft a safe backup checklist",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Write three steps for keeping a copy of important non-secret files.",
                            output = "Three-item checklist",
                            smallerOption = "Write the single first backup step",
                            nextStep = "Test restoring one harmless sample text file.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Confirm recovery",
                    finishCondition = "Restore result verified on a harmless sample file.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Test restoring a harmless sample file",
                            minutes = 20,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.DESK,
                            action = "Copy a dummy note to a backup folder and confirm you can open it again.",
                            output = "Restore result note (no credentials)",
                            smallerOption = "Verify where your sample file is stored",
                            nextStep = "Archive your safety check project.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-speaking",
            interestTag = "Communication",
            dreamTitle = "Improve speaking",
            projectTitle = "Two-minute clear explanation",
            desiredOutcome = "One practiced explanation with a calm self-review note.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Pick and shape the idea",
                    finishCondition = "Topic and short outline chosen.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Pick one topic to explain",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write a topic you enjoy explaining to a friend.",
                            output = "Topic title",
                            smallerOption = "Choose something you read or watched this week",
                            nextStep = "Practice saying the first three sentences aloud.",
                        ),
                        TaskTemplate(
                            title = "Practice a short explanation",
                            minutes = 5,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.OFFLINE,
                            action = "Explain the idea out loud for one minute with no recording needed.",
                            output = "One sentence on what felt clearest",
                            smallerOption = "Write the opening line only",
                            nextStep = "Rehearse a fuller walkthrough when rested.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Rehearse calmly",
                    finishCondition = "Full walkthrough rehearsed with self-review.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Rehearse a short presentation",
                            minutes = 20,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.OFFLINE,
                            action = "Run through beginning, middle, and ending once, pausing between points.",
                            output = "Brief self-review note (no recording required)",
                            smallerOption = "Practice only the closing takeaway",
                            nextStep = "Mark the project complete.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-drawing",
            interestTag = "Art",
            dreamTitle = "Draw more",
            projectTitle = "Three-study sketchbook page",
            desiredOutcome = "One finished small drawing study done privately at your own pace.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Warm up shapes",
                    finishCondition = "First tiny sketch and silhouettes completed.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Sketch a leaf",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.OFFLINE,
                            action = "Draw one quick outline of a leaf or cup from memory or sight.",
                            output = "Offline sketch confirmation or one note",
                            smallerOption = "Draw three relaxed curved lines",
                            nextStep = "Try three tiny silhouettes.",
                        ),
                        TaskTemplate(
                            title = "Try three silhouettes",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.OFFLINE,
                            action = "Fill three small shapes focusing only on outline proportions.",
                            output = "Brief note on which shape surprised you",
                            smallerOption = "Sketch one simple mug silhouette",
                            nextStep = "Spend 20 minutes on one quiet study.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Complete one study",
                    finishCondition = "Finished study confirmed privately.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Finish a small study",
                            minutes = 20,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.OFFLINE,
                            action = "Add light and shadow to one object nearby.",
                            output = "One sentence noting what you enjoyed drawing",
                            smallerOption = "Spend 5 minutes shading one corner",
                            nextStep = "Archive your sketchbook mini-project.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-writing",
            interestTag = "Writing",
            dreamTitle = "Start writing",
            projectTitle = "Draft one short scene",
            desiredOutcome = "A complete short scene saved in your own words.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Find the opening",
                    finishCondition = "Opening sentence and outline saved.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Write one sentence",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write one plain sentence about a place you remember well.",
                            output = "One sentence",
                            smallerOption = "Write five words describing the lighting",
                            nextStep = "Draft a three-beat scene outline.",
                        ),
                        TaskTemplate(
                            title = "Draft a scene outline",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Note who is there, what shifts, and the quiet last image.",
                            output = "Three-line outline",
                            smallerOption = "Write just the last line you imagine",
                            nextStep = "Expand the outline into one short scene.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Finish the draft",
                    finishCondition = "Short scene drafted without over-editing.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Finish a short scene",
                            minutes = 20,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.DESK,
                            action = "Write one rough paragraph or short scene straight through.",
                            output = "Saved draft or offline confirmation",
                            smallerOption = "Write three more sentences from your outline",
                            nextStep = "Enjoy completing your draft.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-fitness",
            interestTag = "Fitness",
            dreamTitle = "Fitness or movement",
            projectTitle = "Gentle weekly movement habit",
            desiredOutcome = "A comfortable, pressure-free movement routine tried once.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Choose something comfortable",
                    finishCondition = "One accessible activity picked and tried.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Choose a comfortable activity",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.ANY,
                            action = "Pick a gentle movement that fits today's energy and body.",
                            output = "Chosen activity name",
                            smallerOption = "Pick a 2-minute seated shoulder roll",
                            nextStep = "Take a suitable 5-minute movement break.",
                        ),
                        TaskTemplate(
                            title = "Take a suitable movement break",
                            minutes = 5,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.OFFLINE,
                            action = "Do your chosen movement at an easy pace, stopping if anything feels uncomfortable.",
                            output = "Private completion note",
                            smallerOption = "Roll shoulders or walk across the room once",
                            nextStep = "Try a full chosen routine when ready.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Complete one routine",
                    finishCondition = "Full user-selected session logged privately.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Complete a user-selected routine",
                            minutes = 20,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.OUTDOOR,
                            action = "Walk, stretch, or exercise at a sustainable pace.",
                            output = "Private completion confirmation",
                            smallerOption = "Take a relaxed 10-minute walk",
                            nextStep = "Mark complete and rest well.",
                        ),
                    ),
                ),
            ),
        ),
        StarterProjectPath(
            id = "path-launch-product",
            interestTag = "Entrepreneurship",
            dreamTitle = "Launch a product",
            projectTitle = "Tiny problem validation",
            desiredOutcome = "One clear user problem statement, three questions, and one experiment note.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Clarify the problem",
                    finishCondition = "Problem statement and three interview questions saved.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Describe one user problem",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write one sentence: who gets stuck, and on what moment?",
                            output = "One-sentence problem statement",
                            smallerOption = "Name one group of people you understand well",
                            nextStep = "Write three open-ended interview questions.",
                        ),
                        TaskTemplate(
                            title = "Write three interview questions",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Write three non-leading questions about past behavior.",
                            output = "Three interview questions",
                            smallerOption = "Write one 'tell me about the last time...' question",
                            nextStep = "Outline a tiny low-fidelity test.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Draft an experiment",
                    finishCondition = "Low-fidelity experiment sketched or written.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Build a low-fidelity experiment",
                            minutes = 40,
                            energy = EnergyBand.HIGH,
                            context = TaskContext.DESK,
                            action = "Sketch a single-page mockup or summary card to test understanding.",
                            output = "Experiment note or summary",
                            smallerOption = "Write the headline and single action button",
                            nextStep = "Review and archive your validation sprint.",
                        ),
                    ),
                ),
            ),
        ),
    )

    fun recommendForInterests(interests: Set<String>): StarterProjectPath {
        if (interests.isEmpty()) return starterPaths.first()
        return starterPaths.firstOrNull { path ->
            interests.any { it.equals(path.interestTag, ignoreCase = true) }
        } ?: starterPaths.first()
    }

    fun buildGenericPath(dreamText: String, interestTag: String): StarterProjectPath {
        val cleanDream = dreamText.trim().ifBlank { "Build a small $interestTag habit" }
        val safeTag = interestTag.ifBlank { "Personal" }
        return StarterProjectPath(
            id = "custom-${safeTag.lowercase().replace(Regex("[^a-z0-9]+"), "-")}",
            interestTag = safeTag,
            dreamTitle = cleanDream,
            projectTitle = cleanDream.take(48),
            desiredOutcome = "One small finished outcome you can point to and keep.",
            milestones = listOf(
                MilestoneTemplate(
                    title = "Start small",
                    finishCondition = "First visible piece saved.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Define what finished looks like",
                            minutes = 2,
                            energy = EnergyBand.LOW,
                            context = TaskContext.PHONE_ONLY,
                            action = "Write one sentence describing the smallest finished result.",
                            output = "One clear sentence",
                            smallerOption = "Pick one word for the outcome",
                            nextStep = "Make one quick rough version.",
                        ),
                        TaskTemplate(
                            title = "Make a rough first version",
                            minutes = 10,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Create an imperfect draft, note, or practice attempt.",
                            output = "Rough draft or private completion note",
                            smallerOption = "Spend 2 minutes listing the ingredients",
                            nextStep = "Spend one focused session completing it.",
                        ),
                    ),
                ),
                MilestoneTemplate(
                    title = "Finish and review",
                    finishCondition = "One completed result saved.",
                    tasks = listOf(
                        TaskTemplate(
                            title = "Complete one small result",
                            minutes = 20,
                            energy = EnergyBand.MEDIUM,
                            context = TaskContext.ANY,
                            action = "Finish your chosen version and write what you learned.",
                            output = "Saved output or reflection note",
                            smallerOption = "Trim it down to half and finish cleanly",
                            nextStep = "Archive this project when you feel done.",
                        ),
                    ),
                ),
            ),
        )
    }

    /**
     * Suggests a concrete small project title from a free-text dream (Section 03.2).
     */
    fun suggestProjectTitle(dreamText: String): String {
        val trimmed = dreamText.trim()
        if (trimmed.isBlank()) return "Build a tiny two-minute habit"
        val lower = trimmed.lowercase()
        return when {
            "android" in lower -> "Build a simple study timer"
            "ai" in lower || "machine learning" in lower || "ml" in lower -> "Tiny classifier experiment"
            "cyber" in lower || "security" in lower -> "Personal backup safety check"
            "speak" in lower || "present" in lower -> "Two-minute clear explanation"
            "draw" in lower || "sketch" in lower || "art" in lower -> "Three-study sketchbook page"
            "writ" in lower || "book" in lower || "story" in lower -> "Draft one short scene"
            "fit" in lower || "workout" in lower || "run" in lower || "move" in lower -> "Gentle weekly movement habit"
            "product" in lower || "startup" in lower || "launch" in lower -> "Tiny problem validation"
            "photo" in lower -> "Five-photo light study"
            "music" in lower || "guitar" in lower || "piano" in lower -> "Learn one short melody"
            "language" in lower -> "Five everyday phrases notebook"
            "read" in lower -> "One-chapter takeaway note"
            "design" in lower -> "Redesign one everyday screen"
            else -> trimmed.take(48)
        }
    }
}
