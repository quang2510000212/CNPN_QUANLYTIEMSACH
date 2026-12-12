<#
  Tạo labels, milestones (Tuần 1-8) và issues (epic + user story) trên GitHub
  từ file issues.json, dùng GitHub CLI (gh).

  Cách chạy (PowerShell, tại thư mục github\):
    gh auth login
    powershell -ExecutionPolicy Bypass -File .\tao-github-issues.ps1 -Repo "ten-tai-khoan/thu-vien-rbac" -StartDate "2026-12-14"

  Chạy lại nhiều lần không bị trùng: issue đã có cùng tiêu đề sẽ được bỏ qua.
#>
param(
    [Parameter(Mandatory = $true)][string]$Repo,
    [string]$StartDate = "",
    [string]$IssuesFile = (Join-Path $PSScriptRoot "issues.json")
)

$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw "Chưa cài GitHub CLI. Tải tại https://cli.github.com rồi chạy: gh auth login"
}
cmd /c "gh auth status >nul 2>&1"
if ($LASTEXITCODE -ne 0) { throw "Chưa đăng nhập GitHub CLI. Chạy: gh auth login" }

$issues = Get-Content -Raw -Encoding UTF8 $IssuesFile | ConvertFrom-Json

# ---------- Labels ----------
$labelColors = @{
    "epic" = "5319E7"; "user-story" = "0E8A16"; "bug" = "D73A4A"
    "role-ba-po" = "FBCA04"; "role-frontend" = "1D76DB"; "role-backend" = "B60205"
    "role-db-devops" = "006B75"; "role-tester-qa" = "C5DEF5"
}
$allLabels = $issues | ForEach-Object { $_.labels } | Sort-Object -Unique
foreach ($l in $allLabels) {
    if ($labelColors.ContainsKey($l)) { $color = $labelColors[$l] }
    elseif ($l -like "EP-*") { $color = "D4C5F9" }
    elseif ($l -like "sp-*") { $color = "EDEDED" }
    else { $color = "BFDADC" }
    gh label create $l --repo $Repo --color $color --force | Out-Null
    Write-Host "Label: $l"
}

# ---------- Milestones (Tuần 1-8) ----------
$existingMs = gh api "repos/$Repo/milestones?state=all&per_page=100" | Out-String | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw "Không đọc được repo $Repo. Kiểm tra tên repo và quyền truy cập." }
$weekPlan = @{
    1 = "Chọn đề tài, khảo sát nghiệp vụ, SRS, use case"
    2 = "UI/UX, ERD, kiến trúc, API contract"
    3 = "CSDL, đăng nhập, phân quyền, CRUD lõi"
    4 = "Nghiệp vụ mượn trả, tìm kiếm, lọc, import/export"
    5 = "Dashboard, thống kê, báo cáo Excel/PDF, thông báo"
    6 = "Kiểm thử unit/integration/manual, sửa lỗi"
    7 = "Triển khai demo, tối ưu giao diện, tài liệu"
    8 = "Bảo vệ đồ án, nộp source và báo cáo"
}
for ($w = 1; $w -le 8; $w++) {
    $title = "Tuần $w"
    if ($existingMs | Where-Object { $_.title -eq $title }) { Write-Host "Milestone đã có: $title"; continue }
    $msArgs = @("api", "repos/$Repo/milestones", "-f", "title=$title", "-f", "description=$($weekPlan[$w])")
    if ($StartDate -ne "") {
        $due = ([datetime]::Parse($StartDate)).AddDays(7 * $w - 1).ToString("yyyy-MM-dd") + "T16:59:59Z"
        $msArgs += @("-f", "due_on=$due")
    }
    gh @msArgs | Out-Null
    Write-Host "Milestone: $title"
}

# ---------- Issues ----------
$existingTitles = (gh issue list --repo $Repo --state all --limit 1000 --json title | Out-String | ConvertFrom-Json).title
$tmp = Join-Path $env:TEMP "gh-issue-body.md"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$created = 0
foreach ($it in $issues) {
    if ($existingTitles -contains $it.title) { Write-Host "Bỏ qua (đã có): $($it.title)"; continue }
    [System.IO.File]::WriteAllText($tmp, $it.body, $utf8NoBom)
    $ghArgs = @("issue", "create", "--repo", $Repo, "--title", $it.title, "--body-file", $tmp,
                "--milestone", $it.milestone, "--label", ($it.labels -join ","))
    gh @ghArgs | Out-Null
    if ($LASTEXITCODE -ne 0) { Write-Warning "Lỗi khi tạo: $($it.title)"; continue }
    $created++
    Write-Host "Issue: $($it.title)"
    Start-Sleep -Milliseconds 800   # tránh giới hạn tốc độ của GitHub
}
Remove-Item $tmp -ErrorAction SilentlyContinue
Write-Host ""
Write-Host "Xong: đã tạo $created issue trên https://github.com/$Repo/issues"
