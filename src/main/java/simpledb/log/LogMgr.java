package simpledb.log;

import simpledb.file.BlockId;
import simpledb.file.FileMgr;
import simpledb.file.Page;

import java.io.IOException;

public class LogMgr {
    private FileMgr fm;
    private String logfile;
    private Page logpage;
    private BlockId currentblk;

    private int latestLSN = 0;
    private int lastSavedLSN = 0;

    public LogMgr(FileMgr fm, String logfile) throws IOException {
        this.fm = fm;
        this.logfile = logfile;

        byte[] b = new byte[fm.blockSize()];
        logpage = new Page(b);

        int logsize = fm.length(logfile);

        if(logsize == 0) {
            currentblk = appendNewBlock();
        } else {
            currentblk = new BlockId(logfile, logsize - 1);
            fm.read(currentblk, logpage);
        }
    }

    public synchronized int append(byte[] logrec) throws IOException {
        int boundary = logpage.getInt(0);
        int recSize = logrec.length;
        int bytesNeeded = recSize + Integer.BYTES;
        if(bytesNeeded > fm.blockSize() - Integer.BYTES) {
            throw new IllegalArgumentException("Log record too large: " + recSize + " bytes");
        }
        if(boundary - bytesNeeded < Integer.BYTES) {
            flush();
            currentblk = appendNewBlock();
            boundary = logpage.getInt(0);
        }
        int recpos = boundary - bytesNeeded;
        logpage.setBytes(recpos, logrec);
        logpage.setInt(0, recpos);
        latestLSN += 1;
        return latestLSN;
    }

    private BlockId appendNewBlock() throws IOException {
        BlockId blk = fm.append(logfile);
        logpage.setInt(0, fm.blockSize());
        fm.write(blk, logpage);
        return blk;
    }

    private void flush() throws IOException {
        fm.write(currentblk, logpage);
        lastSavedLSN = latestLSN;
    }
}
