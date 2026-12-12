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
     - Don't read the conventional commit site/URL if you already know the style
     - Use "!" after the type to indicate a breaking change
     - Use "build(deps)" for dependency bumps
   - Include `Co-Authored-By: Claude <noreply@anthropic.com>` in the commit message

6. **Push**:
   - If the commit was amended: `git push --force-with-lease`
   - Otherwise: `git push -u origin <branch-name>`

7. **Create or update PR**:
   - Check if a PR already exists for this branch with `gh pr view`
   - If no PR exists: use `gh pr create --draft` with the title, body, and labels below
   - If a PR exists: use `gh pr edit` to update the title, body, and labels
   - Title: concise, matching the commit style
   - Body: formatted using this repo's PR template (`.github/PULL_REQUEST_TEMPLATE.md`),
     with an additional footer: `🤖 Generated with [Claude Code](https://claude.ai/claude-code)`
   - Screenshots: if the PR has a visible change, such as different syntax highlighting or
     rendering, add a "Screenshots" section to the body with a two-column table, "Before"
     and "After". Skip this section if before-and-after images wouldn't help a reviewer.
     - The GitHub API can't upload images, so leave the two image cells empty, with a
       placeholder comment in each saying which image goes there. Use an HTML table with
       blank lines around each placeholder, so an image dropped into a cell still renders:
       ```html
       <table>
       <tr><th>Before</th><th>After</th></tr>
       <tr>
       <td>

       <!-- drag before.png here -->

       </td>
       <td>

       <!-- drag after.png here -->

       </td>
       </tr>
       </table>
       ```
     - If possible, create the two images yourself, for example by running the demo app
       (`RSyntaxTextAreaDemo`) with and without the change and saving screenshots, and tell
       the user where they are so they can drag them into the PR description.
   - Labels — add any that are relevant:
     - `bug`, `build`, `ci/cd`, `code-folding`, `dependencies`, `enhancement`, `performance`, `refactor`, `syntax-highlighting`, `word-wrap`
     - Only add a `tests` label if the PR is *only* adding test coverage
