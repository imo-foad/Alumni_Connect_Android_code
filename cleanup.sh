#!/usr/bin/env bash
# تنظيف الملفات اللي اتشالت من الشجرة.
#
# `cp -r` بينسخ وبيضيف، مش بيمسح. فأي ملف بيتشال من الشجرة لازم يتحذف عندك
# بالسكربت ده، وإلا بيفضل في مشروعك وبيقرأ أسماء مش موجودة (ده اللي حصل مع
# AppDestinations.kt في راوند ٢١).
#
# شغّله من جذر المشروع (نفس مكان settings.gradle.kts):
#     bash cleanup.sh
set -u
removed=0
while IFS= read -r path; do
  case "$path" in
    ''|'#'*) continue ;;
  esac
  if [ -e "$path" ]; then
    rm -f "$path"
    echo "removed  $path"
    removed=$((removed + 1))
  else
    echo "absent   $path"
  fi
done <<'PATHS'
app/src/main/java/com/example/alumni_connect_ai_redesign/core/navigation/AppDestinations.kt
app/src/androidTest/java/com/example/alumni_connect_ai_redesign/ExampleInstrumentedTest.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/data/mapper/AdminMapper.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/data/remote/dto/AdminDtos.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/domain/model/AdminModels.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/domain/repository/AdminRepositories.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/admin/domain/AdminReviewValidation.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/ApplicantDetailScreen.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/ApplicantDetailViewModel.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/ApplicantDetailViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/ApplicantsViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyCreateViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyDashboardViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyOpportunitiesViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyOpportunityCreateScreen.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyOpportunityCreateViewModel.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyOpportunityCreateViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyProfileViewModelFactory.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/company/presentation/CompanyTeamViewModelFactory.kt
app/src/test/java/com/example/alumni_connect_ai_redesign/mapper/ApplicantMapperTest.kt
app/src/test/java/com/example/alumni_connect_ai_redesign/mapper/CompanyValidationTest.kt
app/src/test/java/com/example/alumni_connect_ai_redesign/viewmodel/ApplicantDetailViewModelTest.kt
app/src/test/java/com/example/alumni_connect_ai_redesign/viewmodel/CompanyOpportunityCreateViewModelTest.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/profile/presentation/AchievementsScreen.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/profile/presentation/AchievementsViewModel.kt
app/src/main/java/com/example/alumni_connect_ai_redesign/feature/profile/presentation/AchievementsViewModelFactory.kt
app/src/test/java/com/example/alumni_connect_ai_redesign/viewmodel/AchievementsViewModelTest.kt
PATHS
echo "cleanup: $removed ملف اتشال"
