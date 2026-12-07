"""Builds the installer payload from a staging directory, the same way as the original:
PAX tar, sorted, owner 0, no names, mtime 0, files 664, directories 775 (root 755), gzip -9 with no timestamp.

    python3 dev/build_payload.py <staging-dir> <out.tgz>

The staging dir is the server tree without .git and config/config.php (git -C /srv/madix archive HEAD).
The same input always gives the same bytes, so PAYLOAD_SHA256 can be checked by anyone."""
import gzip, io, os, sys, tarfile

src, out = sys.argv[1], sys.argv[2]
buf = io.BytesIO()
with tarfile.open(fileobj=buf, mode='w', format=tarfile.PAX_FORMAT) as tar:
    def add(path, arc):
        st = os.lstat(path)
        ti = tarfile.TarInfo(arc)
        ti.uid = ti.gid = 0
        ti.uname = ti.gname = ''
        ti.mtime = 0
        if os.path.isdir(path):
            ti.type = tarfile.DIRTYPE
            ti.mode = 0o755 if arc == '.' else 0o775
            tar.addfile(ti)
            for name in sorted(os.listdir(path)):
                add(os.path.join(path, name), (arc + '/' + name) if arc != '.' else './' + name)
        elif os.path.islink(path):
            raise SystemExit('symlink in payload: ' + arc)
        else:
            ti.type = tarfile.REGTYPE
            ti.mode = 0o664
            ti.size = st.st_size
            with open(path, 'rb') as f:
                tar.addfile(ti, f)
    add(src, '.')
with open(out, 'wb') as f:
    with gzip.GzipFile(fileobj=f, mode='wb', compresslevel=9, mtime=0, filename='') as gz:
        gz.write(buf.getvalue())
