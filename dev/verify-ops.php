<?php
declare(strict_types=1);
// Pure tests. Run against the unpacked application. No installation or database needed.
use App\Services\{Fleet,NetworkReview as Review};
if(PHP_SAPI!=='cli' || $argc!==2) exit(2);
require $argv[1].'/app/Services/Fleet.php';
require $argv[1].'/app/Services/NetworkReview.php';
date_default_timezone_set('Asia/Gaza');
function check(bool $ok,string $label): void {
    if (!$ok) throw new RuntimeException($label);
    echo "PASS $label\n";
}
check(Review::duration([])===0,'empty period');
check(Review::merge([[2,5],[0,2],[1,3],[9,10],[1,1]])===[[0,5],[9,10]],'touching and overlapping intervals');
check(Review::duration([[4,6],[3,12],[3,12],[6,8],[15,16]])===10,'duplicates and nested windows');
check(Review::duration([[100,90],[5,5]])===0,'ignore empty or reversed events');
check(Review::period('2024-02-29','2024-02-29')===['2024-02-29 00:00:00','2024-03-01 00:00:00'],'include leap day');
foreach([['2025-02-29','2025-03-01'],['2024-12-01','2024-11-30'],['2020-01-01','2023-01-01'],['2099-01-01','2099-02-01']] as [$a,$b]){
    try{ Review::period($a,$b); $rejected=false; }catch(DomainException){$rejected=true;}
    check($rejected,"period rejected $a $b");
}
check(!Fleet::includes(['stage'=>'off','networks'=>'[]'],7),'rollout off');
check(Fleet::includes(['stage'=>'pilot','networks'=>'[7]'],7),'pilot participant');
check(!Fleet::includes(['stage'=>'group','networks'=>'[7,9]'],8),'group excludes unlisted network');
check(Fleet::includes(['stage'=>'hold','networks'=>'[7,9]'],9),'pause preserves existing group');
check(!Fleet::includes(['stage'=>'hold','networks'=>'[7,9]'],10),'pause excludes new networks');
check(Fleet::includes(['stage'=>'all','networks'=>'[]'],8),'full release');
