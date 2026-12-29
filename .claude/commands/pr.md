# Create a Pull Request

Create a branch (if needed), commit staged/unstaged changes, push, and open/update a PR.

## Steps

1. **Check branch status**: Run `git status` and `git branch --show-current`
   - If on `master` or `main`, create a new branch:
     - Analyze the changes to determine a descriptive branch name
     - Use lower-kebab-case (e.g., `add-user-authentication`, `fix-login-bug`)
     - Run `git checkout -b <branch-name>`
   - If already on a feature branch, continue on that branch

2. **Ensure JDK 25 is on the path**. This library requires JDK 25 or later to build.
   Ensure that `java --version` shows `25` or later. If not, search for Java 25 in common
   locaitons for the operating system. If you can't find it, exit early.

3. **Build locally** by running `./gradlew clean build`. If there are any checkstyle
   or spotbugs failure, or javac errors, fix them and rerun this check to verify your changes.
   Don't worry about javac warnings currently - there are 3 that we need to address later,
   but for now can be ignored.

4. **Review changes**: Run `git status` and `git diff` to understand what will be committed

5. **Stage and commit**:
   - Stage relevant files (prefer specific files over `git add -A`)
   - Determine the commit strategy:
     - If the feature branch has no prior commits: create a new commit
     - If the feature branch has a prior commit and a draft PR exists (`gh pr view --json isDraft`): amend the existing commit (`git commit --amend`)
     - If the feature branch has a prior commit and no PR exists, or the PR is not in draft: create a new commit
   - Write a commit message (or update the existing one if needed) using the [conventional commit style](https://www.conventionalcommits.org/en/v1.0.0/)
     - When amending, rewrite the message to describe the commit as it is now, not what
       changed since the last version or why
     - Don't read the conventional commit site/URL if you already know the style
     - When fixing a bug in, or adding a feature to, a single language, use the language
       as the scope: `fix(<lang>):` or `feat(<lang>):`, e.g. `fix(jsp):`. Leave it out if
       the change affects several languages
     - Use "!" after the type, and the scope if there is one, to indicate a breaking change
     - Use "build(deps)" for dependency bumps
   - Include `Co-Authored-By: Claude <noreply@anthropic.com>` in the commit message

6. **Push**:
   - If the commit was amended: `git push --force-with-lease`
   - Otherwise: `git push -u origin <branch-name>`

7. **Create or update PR**:
   - Check if a PR already exists for this branch with `gh pr view`
   - If no PR exists: use `gh pr create --draft` with the title, body, and labels below
   - If a PR exists: use `gh pr edit` to update the title, body, and labels
     - Rewrite the title and body to describe the PR as it is now: its final shape and
       results. Don't describe what changed since the last version, or why something was
       done differently; that belongs in a PR comment, if anywhere.
   - Title: concise, matching the commit style
   - Body: follow `.github/pull_request_template.md`, doing what each section's comment
     says, then remove the instruction comments. Keep the screenshot table's two
     placeholder comments, since the GitHub API can't upload images. End the body with
     `🤖 Generated with [Claude Code](https://claude.ai/claude-code)`.
   - Screenshots: if the template says to include them, take them yourself if possible, for
     example by running the demo app with and without the change. Tell the user where they
     are so they can drag them into the PR.
   - Labels — add any that are relevant:
     - `bug`, `build`, `ci/cd`, `code-folding`, `dependencies`, `enhancement`, `performance`, `refactor`, `syntax-highlighting`, `word-wrap`
     - Only add a `tests` label if the PR is *only* adding test coverage
